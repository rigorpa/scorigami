package com.scorigami.shared.sync

import kotlinx.serialization.json.Json

/**
 * Lenient JSON for everything that crosses a version boundary: phone↔watch sync and
 * .sgcourse / .sghistory files.
 *
 * `ignoreUnknownKeys` lets an older build read data from a newer one — new fields are
 * skipped instead of failing the whole decode. Without it, a watch one release behind
 * lost the round entirely as soon as the phone sent a field it didn't know (e.g.
 * `c2Counts` from 0.6.9 once anyone marked a C2, or `startHole` ≠ 1).
 *
 * Still not covered: renaming or removing a field, or adding one with no default —
 * an older reader treats those as missing and fails. New fields must keep a default.
 */
val SyncJson: Json = Json { ignoreUnknownKeys = true }
