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
