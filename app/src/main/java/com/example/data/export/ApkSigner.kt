package com.example.data.export

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Packages APK entries into a 4-byte aligned ZIP archive signed with both
 * JAR Signature (v1: META-INF/MANIFEST.MF, CERT.SF, CERT.RSA) and
 * APK Signature Scheme v2 (APK Sig Block 42, SHA256withRSA).
 */
object ApkSigner {

    data class ApkZipEntryInput(
        val path: String,
        val bytes: ByteArray,
        val storeUncompressed: Boolean = false
    )

    private data class WrittenEntry(
        val pathBytes: ByteArray,
        val method: Int,
        val crc32: Long,
        val compressedSize: Int,
        val uncompressedSize: Int,
        val localHeaderOffset: Int
    )

    private const val APK_SIG_BLOCK_MAGIC = "APK Sig Block 42"
    private const val APK_SIG_SCHEME_V2_BLOCK_ID = 0x7109871a
    private const val SIG_ALG_RSA_PKCS1_V1_5_WITH_SHA256 = 0x0103
    private const val CHUNK_SIZE = 1024 * 1024

    fun buildSignedApk(entries: List<ApkZipEntryInput>): ByteArray {
        val keyPair = generateRsaKeyPair()
        val serialNumber = BigInteger.valueOf(System.currentTimeMillis().coerceAtLeast(1L))
        val certDer = buildSelfSignedX509Certificate(keyPair, serialNumber)

        val v1Entries = buildV1SignatureEntries(entries, keyPair.private, certDer, serialNumber)
        val allEntries = entries + v1Entries

        // 1. Write ZIP local file entries with 4-byte alignment for STORED entries (e.g., resources.arsc)
        val entriesBuf = ByteArrayOutputStream()
        val written = mutableListOf<WrittenEntry>()

        for (entry in allEntries) {
            val pathBytes = entry.path.toByteArray(Charsets.UTF_8)
            val crc = CRC32().apply { update(entry.bytes) }.value
            val useStored = entry.storeUncompressed
            val payload = if (useStored) entry.bytes else deflateRaw(entry.bytes)
            val method = if (useStored) 0 else 8

            // Align uncompressed payload to 4-byte boundary (required for resources.arsc on Android 11+)
            val extraBytes = if (useStored) {
                val baseDataOffset = entriesBuf.size() + 30 + pathBytes.size
                val pad = (4 - (baseDataOffset % 4)) % 4
                ByteArray(pad)
            } else {
                ByteArray(0)
            }

            val localOffset = entriesBuf.size()
            val lfh = ByteBuffer.allocate(30 + pathBytes.size + extraBytes.size)
                .order(ByteOrder.LITTLE_ENDIAN)
                .apply {
                    putInt(0x04034b50) // Local file header signature
                    putShort(20) // version needed
                    putShort(0x0800.toShort()) // UTF-8 flag
                    putShort(method.toShort())
                    putShort(0) // mod time
                    putShort(0x5421.toShort()) // mod date
                    putInt(crc.toInt())
                    putInt(payload.size)
                    putInt(entry.bytes.size)
                    putShort(pathBytes.size.toShort())
                    putShort(extraBytes.size.toShort())
                    put(pathBytes)
                    put(extraBytes)
                }.array()

            entriesBuf.write(lfh)
            entriesBuf.write(payload)

            written.add(
                WrittenEntry(
                    pathBytes = pathBytes,
                    method = method,
                    crc32 = crc,
                    compressedSize = payload.size,
                    uncompressedSize = entry.bytes.size,
                    localHeaderOffset = localOffset
                )
            )
        }

        val zipEntriesBytes = entriesBuf.toByteArray()

        // 2. Build Central Directory
        val cdBuf = ByteArrayOutputStream()
        for (item in written) {
            val cdfh = ByteBuffer.allocate(46 + item.pathBytes.size)
                .order(ByteOrder.LITTLE_ENDIAN)
                .apply {
                    putInt(0x02014b50) // Central dir header signature
                    putShort(20) // version made by
                    putShort(20) // version needed
                    putShort(0x0800.toShort()) // UTF-8
                    putShort(item.method.toShort())
                    putShort(0)
                    putShort(0x5421.toShort())
                    putInt(item.crc32.toInt())
                    putInt(item.compressedSize)
                    putInt(item.uncompressedSize)
                    putShort(item.pathBytes.size.toShort())
                    putShort(0) // extra length
                    putShort(0) // comment length
                    putShort(0) // disk number
                    putShort(0) // internal attrs
                    putInt(0) // external attrs
                    putInt(item.localHeaderOffset)
                    put(item.pathBytes)
                }.array()
            cdBuf.write(cdfh)
        }
        val cdBytes = cdBuf.toByteArray()

        // 3. Build EOCD pointing to original CD offset for v2 digest calculation
        val eocdForDigest = buildEocd(written.size, cdBytes.size, zipEntriesBytes.size)

        // 4. Compute APK Signature Scheme v2 Signing Block
        val contentDigest = computeApkV2Digest(zipEntriesBytes, cdBytes, eocdForDigest)
        val apkSigBlock = buildApkSigningBlockV2(
            contentDigest = contentDigest,
            certDer = certDer,
            privateKey = keyPair.private,
            publicKeyDer = keyPair.public.encoded
        )

        // 5. Final EOCD with CD offset shifted by apkSigBlock.size
        val finalEocd = buildEocd(
            entryCount = written.size,
            cdSize = cdBytes.size,
            cdOffset = zipEntriesBytes.size + apkSigBlock.size
        )

        return ByteArrayOutputStream(
            zipEntriesBytes.size + apkSigBlock.size + cdBytes.size + finalEocd.size
        ).apply {
            write(zipEntriesBytes)
            write(apkSigBlock)
            write(cdBytes)
            write(finalEocd)
        }.toByteArray()
    }

    private fun buildEocd(entryCount: Int, cdSize: Int, cdOffset: Int): ByteArray =
        ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0x06054b50)
            putShort(0) // disk
            putShort(0) // cd disk
            putShort(entryCount.toShort())
            putShort(entryCount.toShort())
            putInt(cdSize)
            putInt(cdOffset)
            putShort(0) // comment length
        }.array()

    private fun computeApkV2Digest(
        entriesBytes: ByteArray,
        cdBytes: ByteArray,
        eocdBytes: ByteArray
    ): ByteArray {
        val chunkDigests = mutableListOf<ByteArray>()
        fun hashSection(section: ByteArray) {
            var offset = 0
            while (offset < section.size) {
                val len = minOf(CHUNK_SIZE, section.size - offset)
                val md = MessageDigest.getInstance("SHA-256")
                md.update(0xA5.toByte())
                md.update(intToLeBytes(len))
                md.update(section, offset, len)
                chunkDigests.add(md.digest())
                offset += len
            }
        }
        hashSection(entriesBytes)
        hashSection(cdBytes)
        hashSection(eocdBytes)

        val topMd = MessageDigest.getInstance("SHA-256")
        topMd.update(0x5A.toByte())
        topMd.update(intToLeBytes(chunkDigests.size))
        chunkDigests.forEach { topMd.update(it) }
        return topMd.digest()
    }

    private fun buildApkSigningBlockV2(
        contentDigest: ByteArray,
        certDer: ByteArray,
        privateKey: PrivateKey,
        publicKeyDer: ByteArray
    ): ByteArray {
        val digestEntry = ByteBuffer.allocate(8 + contentDigest.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                putInt(SIG_ALG_RSA_PKCS1_V1_5_WITH_SHA256)
                putInt(contentDigest.size)
                put(contentDigest)
            }.array()
        val digestsList = lengthPrefixed(digestEntry)
        val certsList = lengthPrefixed(certDer)
        val attrsList = ByteArray(0)

        val signedData = ByteArrayOutputStream().apply {
            write(lengthPrefixed(digestsList))
            write(lengthPrefixed(certsList))
            write(lengthPrefixed(attrsList))
        }.toByteArray()

        val sigBytes = Signature.getInstance("SHA256withRSA").run {
            initSign(privateKey)
            update(signedData)
            sign()
        }

        val sigEntry = ByteBuffer.allocate(8 + sigBytes.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                putInt(SIG_ALG_RSA_PKCS1_V1_5_WITH_SHA256)
                putInt(sigBytes.size)
                put(sigBytes)
            }.array()
        val signaturesList = lengthPrefixed(sigEntry)

        val signer = ByteArrayOutputStream().apply {
            write(lengthPrefixed(signedData))
            write(lengthPrefixed(signaturesList))
            write(lengthPrefixed(publicKeyDer))
        }.toByteArray()

        val signers = lengthPrefixed(signer)
        val schemeBlockValue = lengthPrefixed(signers)

        // Pair: uint64(id_and_value_len), uint32(id), value
        val pairPayloadLen = 4L + schemeBlockValue.size
        val pairBytes = ByteBuffer.allocate(8 + 4 + schemeBlockValue.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                putLong(pairPayloadLen)
                putInt(APK_SIG_SCHEME_V2_BLOCK_ID)
                put(schemeBlockValue)
            }.array()

        // size_of_block = pairBytes.size + 8 (second size_of_block) + 16 (magic)
        val sizeOfBlock = pairBytes.size.toLong() + 8L + 16L
        return ByteBuffer.allocate(8 + sizeOfBlock.toInt())
            .order(ByteOrder.LITTLE_ENDIAN)
            .apply {
                putLong(sizeOfBlock)
                put(pairBytes)
                putLong(sizeOfBlock)
                put(APK_SIG_BLOCK_MAGIC.toByteArray(Charsets.US_ASCII))
            }.array()
    }

    private fun lengthPrefixed(bytes: ByteArray): ByteArray =
        ByteBuffer.allocate(4 + bytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(bytes.size)
            put(bytes)
        }.array()

    private fun intToLeBytes(value: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()

    private fun deflateRaw(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buf = ByteArray(4096)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            out.write(buf, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun buildV1SignatureEntries(
        entries: List<ApkZipEntryInput>,
        privateKey: PrivateKey,
        certDer: ByteArray,
        serialNumber: BigInteger
    ): List<ApkZipEntryInput> {
        val manifestSections = StringBuilder("Manifest-Version: 1.0\r\nCreated-By: AI All Maker APK Packager\r\n\r\n")
        val sfSections = StringBuilder()

        for (entry in entries) {
            val entryDigestB64 = sha256Base64(entry.bytes)
            val section = "Name: ${entry.path}\r\nSHA-256-Digest: $entryDigestB64\r\n\r\n"
            manifestSections.append(section)
            val sectionDigestB64 = sha256Base64(section.toByteArray(Charsets.UTF_8))
            sfSections.append("Name: ${entry.path}\r\nSHA-256-Digest: $sectionDigestB64\r\n\r\n")
        }

        val manifestBytes = manifestSections.toString().toByteArray(Charsets.UTF_8)
        val sfHeader = "Signature-Version: 1.0\r\nCreated-By: AI All Maker APK Packager\r\nSHA-256-Digest-Manifest: ${sha256Base64(manifestBytes)}\r\n\r\n"
        val sfBytes = (sfHeader + sfSections.toString()).toByteArray(Charsets.UTF_8)

        val sfSignature = Signature.getInstance("SHA256withRSA").run {
            initSign(privateKey)
            update(sfBytes)
            sign()
        }
        val pkcs7Der = buildPkcs7SignedData(certDer, serialNumber, sfSignature)

        return listOf(
            ApkZipEntryInput("META-INF/MANIFEST.MF", manifestBytes),
            ApkZipEntryInput("META-INF/CERT.SF", sfBytes),
            ApkZipEntryInput("META-INF/CERT.RSA", pkcs7Der)
        )
    }

    private fun sha256Base64(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return encodeBase64(digest)
    }

    private fun encodeBase64(data: ByteArray): String {
        val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else -1

            sb.append(table[b0 ushr 2])
            sb.append(table[((b0 and 0x03) shl 4) or (if (b1 >= 0) (b1 ushr 4) else 0)])
            sb.append(if (b1 >= 0) table[((b1 and 0x0F) shl 2) or (if (b2 >= 0) (b2 ushr 6) else 0)] else '=')
            sb.append(if (b2 >= 0) table[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun generateRsaKeyPair(): KeyPair =
        KeyPairGenerator.getInstance("RSA").apply {
            initialize(2048)
        }.generateKeyPair()

    // --- Minimal Pure-Kotlin ASN.1 DER X.509 v3 & PKCS#7 Builders ---

    private fun buildSelfSignedX509Certificate(keyPair: KeyPair, serialNumber: BigInteger): ByteArray {
        val sha256WithRsaAlgId = derSeq(
            derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11)), // sha256WithRSAEncryption
            derNull()
        )
        val name = buildIssuerDn()
        val validity = derSeq(
            derUtcTime("250101000000Z"),
            derUtcTime("491231235959Z")
        )
        val tbsCert = derSeq(
            derContextExplicit(0, derInteger(BigInteger.valueOf(2))), // v3
            derInteger(serialNumber),
            sha256WithRsaAlgId,
            name,
            validity,
            name,
            keyPair.public.encoded // SubjectPublicKeyInfo DER
        )
        val sig = Signature.getInstance("SHA256withRSA").run {
            initSign(keyPair.private)
            update(tbsCert)
            sign()
        }
        return derSeq(
            tbsCert,
            sha256WithRsaAlgId,
            derBitString(sig)
        )
    }

    private fun buildPkcs7SignedData(
        certDer: ByteArray,
        serialNumber: BigInteger,
        signatureBytes: ByteArray
    ): ByteArray {
        val sha256AlgId = derSeq(
            derOid(intArrayOf(2, 16, 840, 1, 101, 3, 4, 2, 1)), // sha256
            derNull()
        )
        val rsaAlgId = derSeq(
            derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 1)), // rsaEncryption
            derNull()
        )
        val dataOid = derOid(intArrayOf(1, 2, 840, 113549, 1, 7, 1)) // pkcs7-data
        val signedDataOid = derOid(intArrayOf(1, 2, 840, 113549, 1, 7, 2)) // pkcs7-signedData

        val issuerAndSerial = derSeq(buildIssuerDn(), derInteger(serialNumber))
        val signerInfo = derSeq(
            derInteger(BigInteger.ONE),
            issuerAndSerial,
            sha256AlgId,
            rsaAlgId,
            derOctetString(signatureBytes)
        )
        val signedData = derSeq(
            derInteger(BigInteger.ONE),
            derSet(sha256AlgId),
            derSeq(dataOid),
            derContextConstructed(0, certDer),
            derSet(signerInfo)
        )
        return derSeq(
            signedDataOid,
            derContextExplicit(0, signedData)
        )
    }

    private fun buildIssuerDn(): ByteArray {
        val cnAttr = derSet(
            derSeq(
                derOid(intArrayOf(2, 5, 4, 3)), // commonName
                derUtf8String("AI All Maker Studio")
            )
        )
        val orgAttr = derSet(
            derSeq(
                derOid(intArrayOf(2, 5, 4, 10)), // organizationName
                derUtf8String("Generated App")
            )
        )
        return derSeq(cnAttr, orgAttr)
    }

    private fun derSeq(vararg items: ByteArray): ByteArray = derTag(0x30, concat(*items))
    private fun derSet(vararg items: ByteArray): ByteArray = derTag(0x31, concat(*items))
    private fun derContextExplicit(tag: Int, inner: ByteArray): ByteArray = derTag(0xA0 or tag, inner)
    private fun derContextConstructed(tag: Int, inner: ByteArray): ByteArray = derTag(0xA0 or tag, inner)
    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)
    private fun derInteger(value: BigInteger): ByteArray = derTag(0x02, value.toByteArray())
    private fun derOctetString(bytes: ByteArray): ByteArray = derTag(0x04, bytes)
    private fun derUtf8String(text: String): ByteArray = derTag(0x0C, text.toByteArray(Charsets.UTF_8))
    private fun derUtcTime(utc: String): ByteArray = derTag(0x17, utc.toByteArray(Charsets.US_ASCII))
    private fun derBitString(bytes: ByteArray): ByteArray = derTag(0x03, byteArrayOf(0x00) + bytes)

    private fun derOid(arcs: IntArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val enc = mutableListOf<Int>()
            enc.add(v and 0x7F)
            v = v ushr 7
            while (v > 0) {
                enc.add((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            for (j in enc.indices.reversed()) {
                out.write(enc[j])
            }
        }
        return derTag(0x06, out.toByteArray())
    }

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val lenBytes = encodeDerLength(content.size)
        return ByteArray(1 + lenBytes.size + content.size).apply {
            this[0] = tag.toByte()
            System.arraycopy(lenBytes, 0, this, 1, lenBytes.size)
            System.arraycopy(content, 0, this, 1 + lenBytes.size, content.size)
        }
    }

    private fun encodeDerLength(length: Int): ByteArray {
        if (length < 128) return byteArrayOf(length.toByte())
        val bytes = mutableListOf<Byte>()
        var v = length
        while (v > 0) {
            bytes.add(0, (v and 0xFF).toByte())
            v = v ushr 8
        }
        return byteArrayOf((0x80 or bytes.size).toByte()) + bytes.toByteArray()
    }

    private fun concat(vararg arrays: ByteArray): ByteArray {
        val total = arrays.sumOf { it.size }
        val result = ByteArray(total)
        var pos = 0
        for (arr in arrays) {
            System.arraycopy(arr, 0, result, pos, arr.size)
            pos += arr.size
        }
        return result
    }
}
