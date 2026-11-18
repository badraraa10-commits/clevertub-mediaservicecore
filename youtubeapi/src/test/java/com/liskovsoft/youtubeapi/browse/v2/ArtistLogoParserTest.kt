package com.liskovsoft.youtubeapi.browse.v2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtistLogoParserTest {
    @Test
    fun parsesTransparentArtistLogoAndRequestsHighResolutionPng() {
        val html = """
            <script id="serialized-server-data">[
              {"artistLogo":{"dictionary":{
                "width":800,
                "height":200,
                "url":"https://is1-ssl.mzstatic.com/image/thumb/{w}x{h}{c}.{f}"
              }}}
            ]</script>
        """.trimIndent()

        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/1000x250bb.png",
            parseArtistLogoUrl(html),
        )
    }

    @Test
    fun returnsNullWhenArtistPageHasNoLogo() {
        val html = """<script id="serialized-server-data">[{"artistLogo":null}]</script>"""

        assertNull(parseArtistLogoUrl(html))
    }
}
