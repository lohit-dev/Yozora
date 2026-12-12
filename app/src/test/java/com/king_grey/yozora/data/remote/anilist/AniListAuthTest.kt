package com.king_grey.yozora.data.remote.anilist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AniListAuthTest {

    @Test
    fun readsTheTokenFromTheRedirectFragment() {
        assertEquals("abc.def-123", AniListAuth.tokenFrom("access_token=abc.def-123&token_type=Bearer&expires_in=31536000"))
    }

    @Test
    fun findsTheTokenWhateverItsPosition() {
        assertEquals("tok", AniListAuth.tokenFrom("token_type=Bearer&access_token=tok"))
    }

    @Test
    fun keepsAnEqualsSignInsideTheToken() {
        assertEquals("a=b", AniListAuth.tokenFrom("access_token=a=b"))
    }

    @Test
    fun noTokenGivesNull() {
        assertNull(AniListAuth.tokenFrom(null))
        assertNull(AniListAuth.tokenFrom(""))
        assertNull(AniListAuth.tokenFrom("error=access_denied&error_description=The+user+denied"))
        assertNull(AniListAuth.tokenFrom("access_token="))
    }
}
