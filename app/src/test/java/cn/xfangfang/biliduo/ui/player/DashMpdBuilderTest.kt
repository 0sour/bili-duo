package cn.xfangfang.biliduo.ui.player

import cn.xfangfang.biliduo.data.model.DashSegmentBase
import cn.xfangfang.biliduo.data.model.DashStream
import com.google.gson.Gson
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.xml.sax.InputSource

class DashMpdBuilderTest {

    private val gson = Gson()

    private fun sampleVideo(
        url: String = "https://upos-hz-mirrorakam.akamaized.net/upgcxcode/video.m4s?a=1&b=2",
        backups: List<String> = listOf(
            "https://upos-sz-mirrorcosov.bilivideo.com/upgcxcode/video.m4s?a=1&b=2",
            url,
        ),
        sar: String = "1:1",
        initRange: String = "0-935",
        indexRange: String = "936-1923",
    ) = DashStream(
        id = 80,
        baseUrl = url,
        backupUrl = backups,
        bandwidth = 1_500_000,
        mimeType = "video/mp4",
        codecs = "avc1.640028",
        width = 1920,
        height = 1080,
        frameRate = "30.000",
        sar = sar,
        startWithSap = 1,
        segmentBaseUpper = DashSegmentBase(
            initializationUpper = initRange,
            indexRangeCamel = indexRange,
        ),
    )

    private fun sampleAudio(
        url: String = "//upos-hz-mirrorakam.akamaized.net/upgcxcode/audio.m4s?k=1&v=2",
        backups: List<String> = listOf("https://upos-sz-mirrorcosov.bilivideo.com/upgcxcode/audio.m4s?k=1&v=2"),
        initRange: String = "0-836",
        indexRange: String = "837-1824",
    ) = DashStream(
        id = 30280,
        baseUrl = url,
        backupUrl = backups,
        bandwidth = 192_000,
        mimeType = "audio/mp4",
        codecs = "mp4a.40.2",
        startWithSap = 1,
        segmentBaseUpper = DashSegmentBase(
            initializationUpper = initRange,
            indexRangeCamel = indexRange,
        ),
    )

    private fun parseXml(xml: String): org.w3c.dom.Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        return factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
    }

    @Test
    fun `gson deserializes camelCase and snake_case SegmentBase fields`() {
        val camelJson = """
            {
              "id": 80,
              "baseUrl": "https://cdn.example.com/v.m4s",
              "backupUrl": ["https://bk.example.com/v.m4s"],
              "bandwidth": 1200000,
              "mimeType": "video/mp4",
              "codecs": "avc1.64001F",
              "width": 1280,
              "height": 720,
              "frameRate": "30.000",
              "sar": "640:639",
              "startWithSap": 1,
              "SegmentBase": {
                "Initialization": "0-935",
                "indexRange": "936-1923"
              }
            }
        """.trimIndent()
        val camel = gson.fromJson(camelJson, DashStream::class.java)
        assertEquals("https://cdn.example.com/v.m4s", camel.getUrl())
        assertEquals(listOf("https://bk.example.com/v.m4s"), camel.getBackupUrls())
        assertEquals("640:639", camel.sar)
        assertEquals(1, camel.resolveStartWithSap())
        assertEquals("0-935", camel.getSegmentBase()?.getInitialization())
        assertEquals("936-1923", camel.getSegmentBase()?.getIndexRange())

        val snakeJson = """
            {
              "id": 30280,
              "base_url": "https://cdn.example.com/a.m4s",
              "backup_url": ["https://bk.example.com/a.m4s"],
              "bandwidth": 197215,
              "mime_type": "audio/mp4",
              "codecs": "mp4a.40.2",
              "frame_rate": "60.000",
              "start_with_sap": 1,
              "segment_base": {
                "initialization": "0-836",
                "index_range": "837-1824"
              }
            }
        """.trimIndent()
        val snake = gson.fromJson(snakeJson, DashStream::class.java)
        assertEquals("https://cdn.example.com/a.m4s", snake.getUrl())
        assertEquals(listOf("https://bk.example.com/a.m4s"), snake.getBackupUrls())
        assertEquals("60.000", snake.resolveFrameRate())
        assertEquals(1, snake.resolveStartWithSap())
        assertEquals("0-836", snake.getSegmentBase()?.getInitialization())
        assertEquals("837-1824", snake.getSegmentBase()?.getIndexRange())
    }

    @Test
    fun `builds valid namespace-aware MPD with video and audio AdaptationSets`() {
        val mpd = buildBilibiliDashMpd(
            video = sampleVideo(),
            audio = sampleAudio(),
            durationMs = 392_576L,
            minBufferTimeSec = 1.5,
        )
        assertNotNull(mpd)
        val doc = parseXml(mpd!!)
        val root = doc.documentElement
        assertEquals("MPD", root.localName)
        assertEquals("urn:mpeg:dash:schema:mpd:2011", root.namespaceURI)
        assertEquals("static", root.getAttribute("type"))
        assertEquals("PT392.576S", root.getAttribute("mediaPresentationDuration"))
        assertEquals("PT1.500S", root.getAttribute("minBufferTime"))

        val adaptationSets = root.getElementsByTagName("AdaptationSet")
        assertEquals(2, adaptationSets.length)

        val videoAs = adaptationSets.item(0) as Element
        assertEquals("video", videoAs.getAttribute("contentType"))
        assertEquals("video/mp4", videoAs.getAttribute("mimeType"))
        val videoRep = videoAs.getElementsByTagName("Representation").item(0) as Element
        assertEquals("v_80", videoRep.getAttribute("id"))
        assertEquals("1920", videoRep.getAttribute("width"))
        assertEquals("1080", videoRep.getAttribute("height"))
        assertEquals("1:1", videoRep.getAttribute("sar"))
        assertEquals("1", videoRep.getAttribute("startWithSAP"))

        val videoBaseUrls = videoRep.getElementsByTagName("BaseURL")
        assertEquals(2, videoBaseUrls.length)
        assertEquals(
            "https://upos-hz-mirrorakam.akamaized.net/upgcxcode/video.m4s?a=1&b=2",
            videoBaseUrls.item(0).textContent,
        )
        assertEquals(
            "https://upos-sz-mirrorcosov.bilivideo.com/upgcxcode/video.m4s?a=1&b=2",
            videoBaseUrls.item(1).textContent,
        )

        val videoSb = videoRep.getElementsByTagName("SegmentBase").item(0) as Element
        assertEquals("936-1923", videoSb.getAttribute("indexRange"))
        assertEquals("true", videoSb.getAttribute("indexRangeExact"))
        val videoInit = videoSb.getElementsByTagName("Initialization").item(0) as Element
        assertEquals("0-935", videoInit.getAttribute("range"))

        val audioAs = adaptationSets.item(1) as Element
        assertEquals("audio", audioAs.getAttribute("contentType"))
        val audioRep = audioAs.getElementsByTagName("Representation").item(0) as Element
        assertEquals("a_30280", audioRep.getAttribute("id"))
        assertFalse(audioRep.hasAttribute("width"))
        assertFalse(audioRep.hasAttribute("height"))
        assertFalse(audioRep.hasAttribute("frameRate"))
        assertFalse(audioRep.hasAttribute("sar"))
        val audioBaseUrls = audioRep.getElementsByTagName("BaseURL")
        assertEquals(2, audioBaseUrls.length)
        assertEquals(
            "https://upos-hz-mirrorakam.akamaized.net/upgcxcode/audio.m4s?k=1&v=2",
            audioBaseUrls.item(0).textContent,
        )
    }

    @Test
    fun `escapes XML special characters in URLs and attributes`() {
        val trickyUrl =
            """https://upos.example.com/v.m4s?a=1&b=x<y>&c="quoted"&d='single'"""
        val mpd = buildBilibiliDashMpd(
            video = sampleVideo(url = trickyUrl, backups = emptyList()),
            audio = null,
            durationMs = 10_000L,
        )
        assertNotNull(mpd)
        assertTrue(mpd!!.contains("&amp;"))
        assertTrue(mpd.contains("&lt;"))
        assertTrue(mpd.contains("&gt;"))
        assertTrue(mpd.contains("&quot;"))
        assertTrue(mpd.contains("&apos;"))

        val doc = parseXml(mpd)
        val baseUrl = doc.getElementsByTagName("BaseURL").item(0).textContent
        assertEquals(trickyUrl, baseUrl)
    }

    @Test
    fun `video-only stream produces single AdaptationSet MPD`() {
        val mpd = buildBilibiliDashMpd(
            video = sampleVideo(),
            audio = null,
            durationMs = 60_000L,
        )
        assertNotNull(mpd)
        val doc = parseXml(mpd!!)
        assertEquals(1, doc.getElementsByTagName("AdaptationSet").length)
    }

    @Test
    fun `returns null when duration or SegmentBase is missing or malformed`() {
        assertNull(buildBilibiliDashMpd(sampleVideo(), sampleAudio(), durationMs = 0L))
        assertNull(buildBilibiliDashMpd(sampleVideo(), sampleAudio(), durationMs = -5L))
        assertNull(buildBilibiliDashMpd(sampleVideo(url = "", backups = emptyList()), null, 10_000L))
        assertNull(buildBilibiliDashMpd(sampleVideo(initRange = ""), null, 10_000L))
        assertNull(buildBilibiliDashMpd(sampleVideo(indexRange = "abc"), null, 10_000L))
        assertNull(buildBilibiliDashMpd(sampleVideo(indexRange = "500-100"), null, 10_000L))
        assertNull(
            buildBilibiliDashMpd(
                video = sampleVideo(),
                audio = sampleAudio(initRange = ""),
                durationMs = 10_000L,
            ),
        )
    }

    @Test
    fun `omits malformed sar safely`() {
        val mpd = buildBilibiliDashMpd(
            video = sampleVideo(sar = "invalid"),
            audio = null,
            durationMs = 10_000L,
        )
        assertNotNull(mpd)
        val doc = parseXml(mpd!!)
        val rep = doc.getElementsByTagName("Representation").item(0) as Element
        assertFalse(rep.hasAttribute("sar"))
    }

    @Test
    fun `urlOffset rotates the primary URL for source retries`() {
        val video = sampleVideo()
        assertEquals(
            listOf(
                "https://upos-hz-mirrorakam.akamaized.net/upgcxcode/video.m4s?a=1&b=2",
                "https://upos-sz-mirrorcosov.bilivideo.com/upgcxcode/video.m4s?a=1&b=2",
            ),
            orderedStreamUrls(video),
        )
        assertEquals(
            listOf(
                "https://upos-sz-mirrorcosov.bilivideo.com/upgcxcode/video.m4s?a=1&b=2",
                "https://upos-hz-mirrorakam.akamaized.net/upgcxcode/video.m4s?a=1&b=2",
            ),
            orderedStreamUrls(video, offset = 1),
        )
        assertEquals(orderedStreamUrls(video), orderedStreamUrls(video, offset = 2))
    }
}
