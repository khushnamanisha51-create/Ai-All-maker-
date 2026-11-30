package com.example.data.export

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Generates Android Binary XML (AXML) for AndroidManifest.xml and a minimal
 * valid Android resource table (resources.arsc) for packaged APKs.
 */
object BinaryManifestBuilder {

    private const val RES_STRING_POOL_TYPE: Short = 0x0001
    private const val RES_TABLE_TYPE: Short = 0x0002
    private const val RES_XML_TYPE: Short = 0x0003
    private const val RES_XML_START_NAMESPACE_TYPE: Short = 0x0100
    private const val RES_XML_END_NAMESPACE_TYPE: Short = 0x0101
    private const val RES_XML_START_ELEMENT_TYPE: Short = 0x0102
    private const val RES_XML_END_ELEMENT_TYPE: Short = 0x0103
    private const val RES_XML_RESOURCE_MAP_TYPE: Short = 0x0180
    private const val RES_TABLE_PACKAGE_TYPE: Short = 0x0200
    private const val RES_TABLE_TYPE_TYPE: Short = 0x0201
    private const val RES_TABLE_TYPE_SPEC_TYPE: Short = 0x0202

    private const val TYPE_STRING: Byte = 0x03
    private const val TYPE_INT_DEC: Byte = 0x10
    private const val TYPE_INT_BOOLEAN: Byte = 0x12

    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    private const val RUNTIME_ACTIVITY = "com.aistudio.runtime.GeneratedAppActivity"

    // Ordered strictly by ascending Android attribute resource ID
    private val ANDROID_ATTRS = listOf(
        "label" to 0x01010001,
        "name" to 0x01010003,
        "exported" to 0x01010010,
        "minSdkVersion" to 0x0101020c,
        "versionCode" to 0x0101021b,
        "versionName" to 0x0101021c,
        "targetSdkVersion" to 0x01010270,
        "allowBackup" to 0x01010280
    )

    private data class XmlAttr(
        val namespaceUri: String?,
        val name: String,
        val resId: Int?,
        val dataType: Byte,
        val rawStringValue: String?,
        val intOrBoolData: Int = 0
    )

    fun buildBinaryManifest(
        packageName: String,
        appName: String,
        versionCode: Int,
        versionName: String,
        minSdk: Int = 24,
        targetSdk: Int = 35
    ): ByteArray {
        val strings = mutableListOf<String>()
        val stringIndex = mutableMapOf<String, Int>()

        fun intern(value: String): Int =
            stringIndex.getOrPut(value) {
                strings.add(value)
                strings.lastIndex
            }

        // Indices 0..ANDROID_ATTRS.lastIndex MUST match the resource map order
        ANDROID_ATTRS.forEach { (attrName, _) -> intern(attrName) }

        intern("android")
        intern(ANDROID_NS)
        intern("manifest")
        intern("uses-sdk")
        intern("application")
        intern("activity")
        intern("intent-filter")
        intern("action")
        intern("category")
        intern("package")
        intern(packageName)
        intern(versionName)
        intern(appName)
        intern(RUNTIME_ACTIVITY)
        intern("android.intent.action.MAIN")
        intern("android.intent.category.LAUNCHER")

        val stringPoolChunk = buildStringPoolChunk(strings)
        val resourceMapChunk = buildResourceMapChunk(ANDROID_ATTRS.map { it.second })

        val xmlBody = ByteArrayOutputStream()
        val nsPrefixIdx = intern("android")
        val nsUriIdx = intern(ANDROID_NS)

        // Start android namespace
        xmlBody.write(buildNamespaceChunk(RES_XML_START_NAMESPACE_TYPE, 1, nsPrefixIdx, nsUriIdx))

        // <manifest>
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 2,
                tagIdx = intern("manifest"),
                nsUriIdx = nsUriIdx,
                attrs = listOf(
                    XmlAttr(ANDROID_NS, "versionCode", 0x0101021b, TYPE_INT_DEC, null, versionCode),
                    XmlAttr(ANDROID_NS, "versionName", 0x0101021c, TYPE_STRING, versionName),
                    XmlAttr(null, "package", null, TYPE_STRING, packageName)
                ),
                intern = ::intern
            )
        )

        // <uses-sdk />
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 3,
                tagIdx = intern("uses-sdk"),
                nsUriIdx = nsUriIdx,
                attrs = listOf(
                    XmlAttr(ANDROID_NS, "minSdkVersion", 0x0101020c, TYPE_INT_DEC, null, minSdk),
                    XmlAttr(ANDROID_NS, "targetSdkVersion", 0x01010270, TYPE_INT_DEC, null, targetSdk)
                ),
                intern = ::intern
            )
        )
        xmlBody.write(buildEndElementChunk(3, intern("uses-sdk")))

        // <application>
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 4,
                tagIdx = intern("application"),
                nsUriIdx = nsUriIdx,
                attrs = listOf(
                    XmlAttr(ANDROID_NS, "label", 0x01010001, TYPE_STRING, appName),
                    XmlAttr(ANDROID_NS, "allowBackup", 0x01010280, TYPE_INT_BOOLEAN, null, -1)
                ),
                intern = ::intern
            )
        )

        // <activity>
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 5,
                tagIdx = intern("activity"),
                nsUriIdx = nsUriIdx,
                attrs = listOf(
                    XmlAttr(ANDROID_NS, "label", 0x01010001, TYPE_STRING, appName),
                    XmlAttr(ANDROID_NS, "name", 0x01010003, TYPE_STRING, RUNTIME_ACTIVITY),
                    XmlAttr(ANDROID_NS, "exported", 0x01010010, TYPE_INT_BOOLEAN, null, -1)
                ),
                intern = ::intern
            )
        )

        // <intent-filter>
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 6,
                tagIdx = intern("intent-filter"),
                nsUriIdx = nsUriIdx,
                attrs = emptyList(),
                intern = ::intern
            )
        )

        // <action android:name="android.intent.action.MAIN" />
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 7,
                tagIdx = intern("action"),
                nsUriIdx = nsUriIdx,
                attrs = listOf(
                    XmlAttr(ANDROID_NS, "name", 0x01010003, TYPE_STRING, "android.intent.action.MAIN")
                ),
                intern = ::intern
            )
        )
        xmlBody.write(buildEndElementChunk(7, intern("action")))

        // <category android:name="android.intent.category.LAUNCHER" />
        xmlBody.write(
            buildStartElementChunk(
                lineNumber = 8,
                tagIdx = intern("category"),
                nsUriIdx = nsUriIdx,
                attrs = listOf(
                    XmlAttr(ANDROID_NS, "name", 0x01010003, TYPE_STRING, "android.intent.category.LAUNCHER")
                ),
                intern = ::intern
            )
        )
        xmlBody.write(buildEndElementChunk(8, intern("category")))

        xmlBody.write(buildEndElementChunk(9, intern("intent-filter")))
        xmlBody.write(buildEndElementChunk(10, intern("activity")))
        xmlBody.write(buildEndElementChunk(11, intern("application")))
        xmlBody.write(buildEndElementChunk(12, intern("manifest")))
        xmlBody.write(buildNamespaceChunk(RES_XML_END_NAMESPACE_TYPE, 12, nsPrefixIdx, nsUriIdx))

        val bodyBytes = xmlBody.toByteArray()
        val totalSize = 8 + stringPoolChunk.size + resourceMapChunk.size + bodyBytes.size
        return ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_XML_TYPE)
            putShort(8)
            putInt(totalSize)
            put(stringPoolChunk)
            put(resourceMapChunk)
            put(bodyBytes)
        }.array()
    }

    fun buildResourcesArsc(packageName: String, appName: String): ByteArray {
        val globalPool = buildStringPoolChunk(listOf(appName))
        val typePool = buildStringPoolChunk(listOf("string"))
        val keyPool = buildStringPoolChunk(listOf("app_name"))

        // ResTable_typeSpec (header=16, 1 entry flag = 4 -> total 20 bytes)
        val typeSpec = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_TABLE_TYPE_SPEC_TYPE)
            putShort(16)
            putInt(20)
            put(1) // id = 1
            put(0)
            putShort(0)
            putInt(1) // entryCount = 1
            putInt(0) // flags[0]
        }.array()

        // ResTable_type: headerSize = 84 (20 + 64-byte ResTable_config), 1 offset (4 bytes), 1 entry (16 bytes) -> 104 bytes
        val typeHeaderSize = 84
        val entryOffsetSize = 4
        val entrySize = 16 // 8-byte ResTable_entry + 8-byte Res_value
        val typeTotalSize = typeHeaderSize + entryOffsetSize + entrySize
        val typeChunk = ByteBuffer.allocate(typeTotalSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_TABLE_TYPE_TYPE)
            putShort(typeHeaderSize.toShort())
            putInt(typeTotalSize)
            put(1) // id = 1 (string)
            put(0)
            putShort(0)
            putInt(1) // entryCount = 1
            putInt(typeHeaderSize + entryOffsetSize) // entriesStart
            // ResTable_config (64 bytes, size = 64, rest = 0)
            putInt(64)
            put(ByteArray(60))
            // entryOffsets[0] = 0
            putInt(0)
            // ResTable_entry
            putShort(8) // size
            putShort(0) // flags
            putInt(0) // key string index ("app_name")
            // Res_value
            putShort(8) // size
            put(0) // res0
            put(TYPE_STRING)
            putInt(0) // global string pool index (appName)
        }.array()

        val pkgHeaderSize = 288 // 0x0120
        val typeStringsOffset = pkgHeaderSize
        val keyStringsOffset = pkgHeaderSize + typePool.size
        val pkgTotalSize = pkgHeaderSize + typePool.size + keyPool.size + typeSpec.size + typeChunk.size

        val pkgChunk = ByteBuffer.allocate(pkgTotalSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_TABLE_PACKAGE_TYPE)
            putShort(pkgHeaderSize.toShort())
            putInt(pkgTotalSize)
            putInt(0x7f) // package id
            // 128 UTF-16LE chars (256 bytes) for packageName
            val nameBytes = ByteArray(256)
            val truncated = packageName.take(127)
            for (i in truncated.indices) {
                val ch = truncated[i].code
                nameBytes[i * 2] = (ch and 0xFF).toByte()
                nameBytes[i * 2 + 1] = ((ch ushr 8) and 0xFF).toByte()
            }
            put(nameBytes)
            putInt(typeStringsOffset)
            putInt(1) // lastPublicType
            putInt(keyStringsOffset)
            putInt(1) // lastPublicKey
            putInt(0) // typeIdOffset
            put(typePool)
            put(keyPool)
            put(typeSpec)
            put(typeChunk)
        }.array()

        val tableHeaderSize = 12
        val totalSize = tableHeaderSize + globalPool.size + pkgChunk.size
        return ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_TABLE_TYPE)
            putShort(tableHeaderSize.toShort())
            putInt(totalSize)
            putInt(1) // packageCount
            put(globalPool)
            put(pkgChunk)
        }.array()
    }

    private fun buildStringPoolChunk(strings: List<String>): ByteArray {
        val offsets = IntArray(strings.size)
        val data = ByteArrayOutputStream()
        for (i in strings.indices) {
            offsets[i] = data.size()
            val s = strings[i]
            val len = s.length
            // Write length (uint16; for >= 0x8000 two uint16s, here strings are short)
            data.write(len and 0xFF)
            data.write((len ushr 8) and 0xFF)
            for (ch in s) {
                val code = ch.code
                data.write(code and 0xFF)
                data.write((code ushr 8) and 0xFF)
            }
            // UTF-16LE null terminator
            data.write(0)
            data.write(0)
        }
        while (data.size() % 4 != 0) {
            data.write(0)
        }
        val rawData = data.toByteArray()
        val headerSize = 28
        val stringsStart = headerSize + strings.size * 4
        val totalSize = stringsStart + rawData.size
        return ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_STRING_POOL_TYPE)
            putShort(headerSize.toShort())
            putInt(totalSize)
            putInt(strings.size)
            putInt(0) // styleCount
            putInt(0) // flags: UTF-16
            putInt(stringsStart)
            putInt(0) // stylesStart
            offsets.forEach { putInt(it) }
            put(rawData)
        }.array()
    }

    private fun buildResourceMapChunk(resIds: List<Int>): ByteArray {
        val size = 8 + resIds.size * 4
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_XML_RESOURCE_MAP_TYPE)
            putShort(8)
            putInt(size)
            resIds.forEach { putInt(it) }
        }.array()
    }

    private fun buildNamespaceChunk(
        type: Short,
        lineNumber: Int,
        prefixIdx: Int,
        uriIdx: Int
    ): ByteArray = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
        putShort(type)
        putShort(16)
        putInt(24)
        putInt(lineNumber)
        putInt(-1) // comment
        putInt(prefixIdx)
        putInt(uriIdx)
    }.array()

    private fun buildStartElementChunk(
        lineNumber: Int,
        tagIdx: Int,
        nsUriIdx: Int,
        attrs: List<XmlAttr>,
        intern: (String) -> Int
    ): ByteArray {
        val sortedAttrs = attrs.sortedBy { it.resId ?: Int.MAX_VALUE }
        val size = 36 + sortedAttrs.size * 20
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_XML_START_ELEMENT_TYPE)
            putShort(16)
            putInt(size)
            putInt(lineNumber)
            putInt(-1) // comment
            putInt(-1) // element namespace
            putInt(tagIdx)
            putShort(20) // attributeStart
            putShort(20) // attributeSize
            putShort(sortedAttrs.size.toShort())
            putShort(0) // idIndex
            putShort(0) // classIndex
            putShort(0) // styleIndex

            sortedAttrs.forEach { attr ->
                val attrNs = if (attr.namespaceUri != null) nsUriIdx else -1
                val attrNameIdx = intern(attr.name)
                val rawValueIdx = if (attr.rawStringValue != null) intern(attr.rawStringValue) else -1
                val dataVal = if (attr.dataType == TYPE_STRING) rawValueIdx else attr.intOrBoolData

                putInt(attrNs)
                putInt(attrNameIdx)
                putInt(rawValueIdx)
                putShort(8) // TypedValue.size
                put(0) // res0
                put(attr.dataType)
                putInt(dataVal)
            }
        }.array()
    }

    private fun buildEndElementChunk(lineNumber: Int, tagIdx: Int): ByteArray =
        ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(RES_XML_END_ELEMENT_TYPE)
            putShort(16)
            putInt(24)
            putInt(lineNumber)
            putInt(-1) // comment
            putInt(-1) // namespace
            putInt(tagIdx)
        }.array()
}
