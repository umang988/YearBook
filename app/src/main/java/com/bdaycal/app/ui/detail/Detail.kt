package com.bdaycal.app.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.domain.Upcoming
import com.bdaycal.app.domain.celebrationDate
import com.bdaycal.app.domain.dayMonthYear
import com.bdaycal.app.domain.daysPhrase
import com.bdaycal.app.domain.longDay
import com.bdaycal.app.domain.occasion
import com.bdaycal.app.domain.ordinal
import com.bdaycal.app.domain.sinceVerb
import com.bdaycal.app.ui.components.Bar
import com.bdaycal.app.ui.components.BoxLabel
import com.bdaycal.app.ui.components.CloudTitle
import com.bdaycal.app.ui.components.ConfettiBurst
import com.bdaycal.app.ui.components.Doodle
import com.bdaycal.app.ui.components.Drawn
import com.bdaycal.app.ui.components.FavoriteFloaters
import com.bdaycal.app.ui.components.FriendPicker
import com.bdaycal.app.ui.components.NotebookPage
import com.bdaycal.app.ui.components.PersonFace
import com.bdaycal.app.ui.components.RoundButton
import com.bdaycal.app.ui.components.WonkyPillShape
import com.bdaycal.app.ui.components.seedOf
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type

private val DetailDoodles = listOf(
    Doodle(star = true, x = 62.dp, y = 168.dp, size = 18.dp, rotation = -8f),
    Doodle(star = false, x = 68.dp, y = 126.dp, size = 20.dp, rotation = 12f, fromRight = true),
    Doodle(star = true, x = 50.dp, y = 196.dp, size = 14.dp, fromRight = true),
    Doodle(star = false, x = 6.dp, y = 420.dp, size = 16.dp, rotation = -12f),
    Doodle(star = true, x = 8.dp, y = 520.dp, size = 16.dp, fromRight = true),
    Doodle(star = false, x = 170.dp, y = 740.dp, size = 16.dp),
)

/** The count and when it started, under a label that suits the kind: "Turning" / "31, born 13 December 1995". */
private fun Upcoming.milestoneBox(): Pair<String, String>? {
    val b = birthday
    val n = years
    val y = b.year
    if (n == null || y == null) {
        return if (b.kind == Kind.BIRTHDAY) null else "Occasion" to b.occasion()
    }
    val since = celebrationDate(b.month, b.day, y).dayMonthYear()
    return when (b.kind) {
        Kind.BIRTHDAY -> "Turning" to "$n, born $since"
        Kind.MARRIAGE, Kind.ENGAGEMENT -> "Anniversary" to "${ordinal(n)}, ${b.sinceVerb().lowercase()} $since"
        Kind.DEATH -> "Remembering" to "${ordinal(n)} year, passed away $since"
        Kind.OTHER -> b.occasion() to "${if (n == 1) "1 year" else "$n years"}, since $since"
    }
}

@Composable
fun DetailContent(
    item: Upcoming,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onFavorite: (Favorite) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaper.current
    val b = item.birthday
    val party = item.daysUntil == 0 && b.kind.celebratory
    // Hearts or stars round a favourite's face, except on a remembrance page, which stays quiet.
    val motif = if (b.kind == Kind.DEATH) Favorite.NONE else b.favorite
    var confettiPlayed by rememberSaveable { mutableStateOf(false) }
    NotebookPage(DetailDoodles, modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                CloudTitle(
                    b.name,
                    Modifier.align(Alignment.TopCenter).padding(horizontal = 44.dp),
                    style = Type.cloud.copy(fontSize = 24.sp),
                    minWidth = 230.dp,
                    height = 88.dp,
                )
                RoundButton("Back", seed = 51f, onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                    Drawn.Back(paper.label)
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.padding(top = if (party) 40.dp else 0.dp)) {
                PersonFace(b, 104.dp, Modifier.rotate(-4f), hat = party)
                FavoriteFloaters(motif, Modifier.matchParentSize().scale(1.3f))
            }
            Spacer(Modifier.height(10.dp))
            val pill = remember { WonkyPillShape(53f) }
            Text(
                daysPhrase(item.daysUntil),
                style = Type.label.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = Kawaii.CardInk,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 112.dp)
                    .background(Kawaii.Cloud, pill)
                    .padding(horizontal = 16.dp, vertical = 5.dp),
            )

            Spacer(Modifier.height(18.dp))
            FriendPicker(b.favorite, onFavorite)

            Spacer(Modifier.height(18.dp))
            Field("Date", item.date.longDay(), seed = 21f)
            item.milestoneBox()?.let { (label, value) ->
                Spacer(Modifier.height(14.dp))
                Field(label, value, seed = 22f)
            }
            if (b.note.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Field("Note", b.note.trim(), seed = 23f)
            }

            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Bar(
                    seed = seedOf(b.id, 24),
                    minHeight = 48.dp,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                ) {
                    Spacer(Modifier.weight(1f))
                    Drawn.Pencil(fill = paper.sheet, stroke = paper.label)
                    Spacer(Modifier.width(8.dp))
                    Text("Edit", style = Type.button, color = paper.barInk)
                    Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.width(12.dp))
                RoundButton("Delete", seed = 55f, onClick = onDelete, size = 48.dp) {
                    Drawn.Trash(paper.label)
                }
            }
        }
        // A favourite's page throws its own heart confetti on the day.
        if (party && b.favorite.isFavorite && !confettiPlayed) {
            ConfettiBurst(Modifier.matchParentSize(), seed = 11, favorite = b.favorite, onFinished = { confettiPlayed = true })
        }
    }
}

/** A lilac label over a lavender box holding the value. */
@Composable
private fun Field(label: String, value: String, seed: Float) {
    val paper = LocalPaper.current
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxLabel(label)
        Spacer(Modifier.height(6.dp))
        Bar(seed = seed) {
            Text(
                value,
                style = Type.field,
                color = paper.barInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
