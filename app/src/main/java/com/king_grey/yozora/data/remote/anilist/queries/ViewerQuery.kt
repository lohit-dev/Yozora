package com.king_grey.yozora.data.remote.anilist.queries

/** Who the access token belongs to. Needs the token. */
const val ViewerQuery = """
query Viewer {
  Viewer {
    id
    name
    avatar { large }
  }
}
"""

/** The signed-in user's anime totals. Needs the token. */
const val ViewerStatsQuery = """
query ViewerStats {
  Viewer {
    statistics {
      anime {
        count
        minutesWatched
        statuses { status count }
      }
    }
  }
}
"""
