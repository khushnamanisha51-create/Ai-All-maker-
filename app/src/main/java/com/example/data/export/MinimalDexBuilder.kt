package com.example.data.export

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.zip.Adler32

/**
 * Generates a minimal, specification-compliant Dalvik Executable (classes.dex, v035)
 * containing `com.aistudio.runtime.GeneratedAppActivity` extending `android.app.Activity`.
 * On launch, it initializes a WebView with JS & DOM storage enabled and loads
 * `file:///android_asset/index.html`.
 */
object MinimalDexBuilder {

    private data class ProtoSpec(
        val shorty: String,
        val returnType: String,
        val params: List<String>
    )

    private data class MethodSpec(
        val classDesc: String,
        val name: String,
        val proto: ProtoSpec
    )

    private data class MapEntry(
        val type: Short,
        val size: Int,
        val offset: Int
    )

    private const val ACTIVITY_DESC = "Landroid/app/Activity;"
    private const val BUNDLE_DESC = "Landroid/os/Bundle;"
    private const val CONTEXT_DESC = "Landroid/content/Context;"
    private const val VIEW_DESC = "Landroid/view/View;"
    private const val WEBSETTINGS_DESC = "Landroid/webkit/WebSettings;"
    private const val WEBVIEW_DESC = "Landroid/webkit/WebView;"
    private const val STRING_DESC = "Ljava/lang/String;"
    private const val GENERATED_ACTIVITY_DESC = "Lcom/aistudio/runtime/GeneratedAppActivity;"
    private const val ASSET_URL = "file:///android_asset/index.html"

    fun buildRuntimeDex(): ByteArray {
        val protoVoid = ProtoSpec("V", "V", emptyList())
        val protoBundleVoid = ProtoSpec("VL", "V", listOf(BUNDLE_DESC))
        val protoContextVoid = ProtoSpec("VL", "V", listOf(CONTEXT_DESC))
        val protoViewVoid = ProtoSpec("VL", "V", listOf(VIEW_DESC))
        val protoStringVoid = ProtoSpec("VL", "V", listOf(STRING_DESC))
        val protoBoolVoid = ProtoSpec("VZ", "V", listOf("Z"))
        val protoGetSettings = ProtoSpec("L", WEBSETTINGS_DESC, emptyList())

        val methodsRaw = listOf(
            MethodSpec(ACTIVITY_DESC, "<init>", protoVoid),
            MethodSpec(ACTIVITY_DESC, "onCreate", protoBundleVoid),
            MethodSpec(ACTIVITY_DESC, "setContentView", protoViewVoid),
            MethodSpec(WEBSETTINGS_DESC, "setDomStorageEnabled", protoBoolVoid),
            MethodSpec(WEBSETTINGS_DESC, "setJavaScriptEnabled", protoBoolVoid),
            MethodSpec(WEBVIEW_DESC, "<init>", protoContextVoid),
            MethodSpec(WEBVIEW_DESC, "getSettings", protoGetSettings),
            MethodSpec(WEBVIEW_DESC, "loadUrl", protoStringVoid),
            MethodSpec(GENERATED_ACTIVITY_DESC, "<init>", protoVoid),
            MethodSpec(GENERATED_ACTIVITY_DESC, "onCreate", protoBundleVoid)
        )

        val typeStrings = listOf(
            ACTIVITY_DESC,
            CONTEXT_DESC,
            BUNDLE_DESC,
            VIEW_DESC,
            WEBSETTINGS_DESC,
            WEBVIEW_DESC,
            GENERATED_ACTIVITY_DESC,
            STRING_DESC,
            "V",
            "Z"
        )

        val allStrings = (
            typeStrings +
                methodsRaw.map { it.name } +
                methodsRaw.map { it.proto.shorty } +
                listOf(ASSET_URL)
            ).distinct().sortedWith { a, b -> compareMutf8(a, b) }

        val strIdx = allStrings.withIndex().associate { it.value to it.index }

        val sortedTypes = typeStrings.sortedBy { strIdx.getValue(it) }
        val typeIdx = sortedTypes.withIndex().associate { it.value to it.index }

        val distinctProtos = methodsRaw.map { it.proto }.distinct().sortedWith(
            Comparator { a, b ->
                val retCmp = typeIdx.getValue(a.returnType).compareTo(typeIdx.getValue(b.returnType))
                if (retCmp != 0) return@Comparator retCmp
                val minLen = minOf(a.params.size, b.params.size)
                for (i in 0 until minLen) {
                    val pCmp = typeIdx.getValue(a.params[i]).compareTo(typeIdx.getValue(b.params[i]))
                    if (pCmp != 0) return@Comparator pCmp
                }
                a.params.size.compareTo(b.params.size)
            }
        )
        val protoIdx = distinctProtos.withIndex().associate { it.value to it.index }

        val sortedMethods = methodsRaw.sortedWith(
            Comparator { a, b ->
                val cCmp = typeIdx.getValue(a.classDesc).compareTo(typeIdx.getValue(b.classDesc))
                if (cCmp != 0) return@Comparator cCmp
                val nCmp = strIdx.getValue(a.name).compareTo(strIdx.getValue(b.name))
                if (nCmp != 0) return@Comparator nCmp
                protoIdx.getValue(a.proto).compareTo(protoIdx.getValue(b.proto))
            }
        )
        val methodIdx = sortedMethods.withIndex().associate { it.value to it.index }

        // Layout offsets
        val headerSize = 0x70
        val stringIdsOff = headerSize
        val stringIdsSize = allStrings.size
        val typeIdsOff = stringIdsOff + stringIdsSize * 4
        val typeIdsSize = sortedTypes.size
        val protoIdsOff = typeIdsOff + typeIdsSize * 4
        val protoIdsSize = distinctProtos.size
        val methodIdsOff = protoIdsOff + protoIdsSize * 12
        val methodIdsSize = sortedMethods.size
        val classDefsOff = methodIdsOff + methodIdsSize * 8
        val classDefsSize = 1
        val dataOff = classDefsOff + classDefsSize * 32

        val dataBuf = ByteArrayOutputStream()
        fun currentAbsOff(): Int = dataOff + dataBuf.size()
        fun align4() {
            while (currentAbsOff() % 4 != 0) dataBuf.write(0)
        }

        // 1. Type lists for protos with parameters
        val protoParamOffsets = mutableMapOf<ProtoSpec, Int>()
        val protosWithParams = distinctProtos.filter { it.params.isNotEmpty() }
        var firstTypeListOff = 0
        protosWithParams.forEachIndexed { idx, proto ->
            align4()
            val off = currentAbsOff()
            if (idx == 0) firstTypeListOff = off
            protoParamOffsets[proto] = off
            writeIntLe(dataBuf, proto.params.size)
            proto.params.forEach { paramType ->
                writeShortLe(dataBuf, typeIdx.getValue(paramType))
            }
        }

        // 2. Code items (<init> and onCreate)
        align4()
        val firstCodeItemOff = currentAbsOff()
        val initCodeOff = currentAbsOff()
        val initInsns = buildInitInsns(
            superInitMethodIdx = methodIdx.getValue(MethodSpec(ACTIVITY_DESC, "<init>", protoVoid))
        )
        writeCodeItem(dataBuf, registersSize = 1, insSize = 1, outsSize = 1, insns = initInsns)

        align4()
        val onCreateCodeOff = currentAbsOff()
        val onCreateInsns = buildOnCreateInsns(
            superOnCreateIdx = methodIdx.getValue(MethodSpec(ACTIVITY_DESC, "onCreate", protoBundleVoid)),
            webViewTypeIdx = typeIdx.getValue(WEBVIEW_DESC),
            webViewInitIdx = methodIdx.getValue(MethodSpec(WEBVIEW_DESC, "<init>", protoContextVoid)),
            getSettingsIdx = methodIdx.getValue(MethodSpec(WEBVIEW_DESC, "getSettings", protoGetSettings)),
            setJsEnabledIdx = methodIdx.getValue(MethodSpec(WEBSETTINGS_DESC, "setJavaScriptEnabled", protoBoolVoid)),
            setDomStorageIdx = methodIdx.getValue(MethodSpec(WEBSETTINGS_DESC, "setDomStorageEnabled", protoBoolVoid)),
            assetUrlStrIdx = strIdx.getValue(ASSET_URL),
            loadUrlIdx = methodIdx.getValue(MethodSpec(WEBVIEW_DESC, "loadUrl", protoStringVoid)),
            setContentViewIdx = methodIdx.getValue(MethodSpec(ACTIVITY_DESC, "setContentView", protoViewVoid))
        )
        writeCodeItem(dataBuf, registersSize = 5, insSize = 2, outsSize = 2, insns = onCreateInsns)

        // 3. String data items
        val stringDataOffsets = IntArray(allStrings.size)
        val firstStringDataOff = currentAbsOff()
        allStrings.forEachIndexed { i, str ->
            stringDataOffsets[i] = currentAbsOff()
            writeUleb128(dataBuf, str.length)
            dataBuf.write(str.toByteArray(Charsets.UTF_8))
            dataBuf.write(0)
        }

        // 4. Class data item
        val classDataOff = currentAbsOff()
        writeUleb128(dataBuf, 0) // static_fields_size
        writeUleb128(dataBuf, 0) // instance_fields_size
        writeUleb128(dataBuf, 1) // direct_methods_size
        writeUleb128(dataBuf, 1) // virtual_methods_size

        val genInitIdx = methodIdx.getValue(MethodSpec(GENERATED_ACTIVITY_DESC, "<init>", protoVoid))
        val genOnCreateIdx = methodIdx.getValue(MethodSpec(GENERATED_ACTIVITY_DESC, "onCreate", protoBundleVoid))

        // direct method: <init>
        writeUleb128(dataBuf, genInitIdx)
        writeUleb128(dataBuf, 0x10001) // ACC_PUBLIC | ACC_CONSTRUCTOR
        writeUleb128(dataBuf, initCodeOff)

        // virtual method: onCreate
        writeUleb128(dataBuf, genOnCreateIdx)
        writeUleb128(dataBuf, 0x0004) // ACC_PROTECTED
        writeUleb128(dataBuf, onCreateCodeOff)

        // 5. Map list
        align4()
        val mapOff = currentAbsOff()
        val mapEntries = mutableListOf(
            MapEntry(0x0000, 1, 0),
            MapEntry(0x0001, stringIdsSize, stringIdsOff),
            MapEntry(0x0002, typeIdsSize, typeIdsOff),
            MapEntry(0x0003, protoIdsSize, protoIdsOff),
            MapEntry(0x0005, methodIdsSize, methodIdsOff),
            MapEntry(0x0006, classDefsSize, classDefsOff)
        )
        if (protosWithParams.isNotEmpty()) {
            mapEntries.add(MapEntry(0x1001, protosWithParams.size, firstTypeListOff))
        }
        mapEntries.add(MapEntry(0x2001, 2, firstCodeItemOff))
        mapEntries.add(MapEntry(0x2002, allStrings.size, firstStringDataOff))
        mapEntries.add(MapEntry(0x2000, 1, classDataOff))
        mapEntries.add(MapEntry(0x1000, 1, mapOff))

        writeIntLe(dataBuf, mapEntries.size)
        mapEntries.forEach { entry ->
            writeShortLe(dataBuf, entry.type.toInt())
            writeShortLe(dataBuf, 0)
            writeIntLe(dataBuf, entry.size)
            writeIntLe(dataBuf, entry.offset)
        }
        align4()

        val dataBytes = dataBuf.toByteArray()
        val fileSize = dataOff + dataBytes.size

        val dex = ByteBuffer.allocate(fileSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            // Header
            put("dex\n035\u0000".toByteArray(Charsets.US_ASCII))
            putInt(0) // checksum placeholder
            put(ByteArray(20)) // sha1 placeholder
            putInt(fileSize)
            putInt(headerSize)
            putInt(0x12345678)
            putInt(0) // link_size
            putInt(0) // link_off
            putInt(mapOff)
            putInt(stringIdsSize)
            putInt(stringIdsOff)
            putInt(typeIdsSize)
            putInt(typeIdsOff)
            putInt(protoIdsSize)
            putInt(protoIdsOff)
            putInt(0) // field_ids_size
            putInt(0) // field_ids_off
            putInt(methodIdsSize)
            putInt(methodIdsOff)
            putInt(classDefsSize)
            putInt(classDefsOff)
            putInt(dataBytes.size)
            putInt(dataOff)

            // string_ids
            stringDataOffsets.forEach { putInt(it) }

            // type_ids
            sortedTypes.forEach { putInt(strIdx.getValue(it)) }

            // proto_ids
            distinctProtos.forEach { proto ->
                putInt(strIdx.getValue(proto.shorty))
                putInt(typeIdx.getValue(proto.returnType))
                putInt(protoParamOffsets[proto] ?: 0)
            }

            // method_ids
            sortedMethods.forEach { m ->
                putShort(typeIdx.getValue(m.classDesc).toShort())
                putShort(protoIdx.getValue(m.proto).toShort())
                putInt(strIdx.getValue(m.name))
            }

            // class_defs
            putInt(typeIdx.getValue(GENERATED_ACTIVITY_DESC))
            putInt(0x0001) // ACC_PUBLIC
            putInt(typeIdx.getValue(ACTIVITY_DESC))
            putInt(0) // interfaces_off
            putInt(-1) // source_file_idx (NO_INDEX)
            putInt(0) // annotations_off
            putInt(classDataOff)
            putInt(0) // static_values_off

            // data section
            put(dataBytes)
        }.array()

        // Patch SHA-1 signature over bytes [32..fileSize)
        val sha1 = MessageDigest.getInstance("SHA-1").apply {
            update(dex, 32, dex.size - 32)
        }.digest()
        System.arraycopy(sha1, 0, dex, 12, 20)

        // Patch Adler-32 checksum over bytes [12..fileSize)
        val adler = Adler32().apply {
            update(dex, 12, dex.size - 12)
        }.value.toInt()
        ByteBuffer.wrap(dex, 8, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(adler)

        return dex
    }

    private fun buildInitInsns(superInitMethodIdx: Int): ShortArray = shortArrayOf(
        // invoke-direct {v0}, Activity.<init>()V
        0x1070.toShort(),
        superInitMethodIdx.toShort(),
        0x0000.toShort(),
        // return-void
        0x000e.toShort()
    )

    private fun buildOnCreateInsns(
        superOnCreateIdx: Int,
        webViewTypeIdx: Int,
        webViewInitIdx: Int,
        getSettingsIdx: Int,
        setJsEnabledIdx: Int,
        setDomStorageIdx: Int,
        assetUrlStrIdx: Int,
        loadUrlIdx: Int,
        setContentViewIdx: Int
    ): ShortArray = shortArrayOf(
        // invoke-super {v3, v4}, Activity.onCreate(Bundle)V
        0x206f.toShort(), superOnCreateIdx.toShort(), 0x0043.toShort(),
        // new-instance v0, WebView
        0x0022.toShort(), webViewTypeIdx.toShort(),
        // invoke-direct {v0, v3}, WebView.<init>(Context)V
        0x2070.toShort(), webViewInitIdx.toShort(), 0x0030.toShort(),
        // invoke-virtual {v0}, WebView.getSettings()WebSettings
        0x106e.toShort(), getSettingsIdx.toShort(), 0x0000.toShort(),
        // move-result-object v1
        0x010c.toShort(),
        // const/4 v2, 1
        0x1212.toShort(),
        // invoke-virtual {v1, v2}, WebSettings.setJavaScriptEnabled(Z)V
        0x206e.toShort(), setJsEnabledIdx.toShort(), 0x0021.toShort(),
        // invoke-virtual {v1, v2}, WebSettings.setDomStorageEnabled(Z)V
        0x206e.toShort(), setDomStorageIdx.toShort(), 0x0021.toShort(),
        // const-string v1, "file:///android_asset/index.html"
        0x011a.toShort(), assetUrlStrIdx.toShort(),
        // invoke-virtual {v0, v1}, WebView.loadUrl(String)V
        0x206e.toShort(), loadUrlIdx.toShort(), 0x0010.toShort(),
        // invoke-virtual {v3, v0}, Activity.setContentView(View)V
        0x206e.toShort(), setContentViewIdx.toShort(), 0x0003.toShort(),
        // return-void
        0x000e.toShort()
    )

    private fun writeCodeItem(
        out: ByteArrayOutputStream,
        registersSize: Int,
        insSize: Int,
        outsSize: Int,
        insns: ShortArray
    ) {
        writeShortLe(out, registersSize)
        writeShortLe(out, insSize)
        writeShortLe(out, outsSize)
        writeShortLe(out, 0) // tries_size
        writeIntLe(out, 0) // debug_info_off
        writeIntLe(out, insns.size)
        insns.forEach { writeShortLe(out, it.toInt()) }
    }

    private fun writeShortLe(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun writeIntLe(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeUleb128(out: ByteArrayOutputStream, value: Int) {
        var remaining = value
        do {
            var byteVal = remaining and 0x7F
            remaining = remaining ushr 7
            if (remaining != 0) byteVal = byteVal or 0x80
            out.write(byteVal)
        } while (remaining != 0)
    }

    private fun compareMutf8(a: String, b: String): Int {
        val len = minOf(a.length, b.length)
        for (i in 0 until len) {
            val ca = a[i].code
            val cb = b[i].code
            if (ca != cb) return ca - cb
        }
        return a.length - b.length
    }
}
