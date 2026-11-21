package uz.alien.dictup.feature.lesson

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.ads.AdQuotaState
import uz.alien.dictup.core.ads.AdsManager.RewardedOutcome
import uz.alien.dictup.core.ads.rememberAdsManager
import uz.alien.dictup.core.designsystem.component.AppDialog
import uz.alien.dictup.core.designsystem.theme.AppFonts
import uz.alien.dictup.core.designsystem.theme.AppPalette
import uz.alien.dictup.core.designsystem.theme.AppShapes
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Story
import uz.alien.dictup.core.model.UnitRef

/**
 * Hikoyani o'qish rejimi kuniga 3 ta rewarded reklama evaziga ochiladi (eskisidagidek):
 *  - bugun reklama evaziga ochilgan hikoya qayta reklamasiz ochiladi;
 *  - limit tugagan yoki reklama tayyor bo'lmasa, kutdirmasdan ochiladi;
 *  - reklama oxirigacha ko'rilmasa ochilmaydi.
 *
 * @return hikoyani ochish funksiyasi (kerak bo'lsa avval dialog chiqadi)
 */
@Composable
fun rememberStoryAdGate(onOpenStory: (UnitRef, Story) -> Unit): (UnitRef, Story) -> Unit {
    val ads = rememberAdsManager()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingStory?>(null) }

    LifecycleResumeEffect(ads) {
        ads.preloadRewarded()
        onPauseOrDispose { }
    }

    pending?.let { story ->
        StoryAdDialog(
            shownToday = story.shownToday,
            onWatch = {
                pending = null
                scope.launch {
                    val outcome = activity?.let { ads.showStoryAd(it, story.key) } ?: RewardedOutcome.Unavailable
                    if (outcome != RewardedOutcome.Skipped) onOpenStory(story.unit, story.story)
                }
            },
            onDismiss = { pending = null },
        )
    }

    return { unit, story ->
        scope.launch {
            val key = storyKey(unit, story)
            val offer = ads.storyOffer(key)
            if (offer == null) onOpenStory(unit, story) else pending = PendingStory(unit, story, key, offer.shownToday)
        }
    }
}

private class PendingStory(val unit: UnitRef, val story: Story, val key: String, val shownToday: Int)

/** Eskisidagi kalit: yangilangan foydalanuvchining bugun ochgan hikoyalari ochiq qoladi. */
private fun storyKey(unit: UnitRef, story: Story) = "${unit.course.id}:${unit.part}:${unit.unit}:${story.title}"

/** Eski `story_ad_dialog`. */
@Composable
private fun StoryAdDialog(shownToday: Int, onWatch: () -> Unit, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    AppDialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.background, AppShapes.Corner20)
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.story_ad_title),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, color = colors.primaryText,
                ),
            )
            Text(
                text = stringResource(R.string.story_ad_message),
                modifier = Modifier.padding(top = 8.dp),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 15.sp,
                    color = colors.secondaryText, textAlign = TextAlign.Center,
                ),
            )
            Text(
                text = stringResource(R.string.story_ad_count, shownToday, AdQuotaState.DAILY_LIMIT),
                modifier = Modifier
                    .padding(top = 14.dp)
                    .background(colors.cardBackground, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                style = AppTextStyle(
                    fontFamily = AppFonts.Golos, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, color = colors.primaryText,
                ),
            )
            DialogButton(
                text = stringResource(R.string.story_ad_watch),
                onClick = onWatch,
                primary = true,
                modifier = Modifier.padding(top = 20.dp).height(52.dp),
            )
            DialogButton(
                text = stringResource(R.string.story_ad_cancel),
                onClick = onDismiss,
                primary = false,
                modifier = Modifier.padding(top = 4.dp).height(48.dp),
            )
        }
    }
}

@Composable
private fun DialogButton(text: String, onClick: () -> Unit, primary: Boolean, modifier: Modifier) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppShapes.Corner16)
            .then(if (primary) Modifier.background(colors.primary) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AppTextStyle(
                fontFamily = AppFonts.Golos,
                fontSize = if (primary) 16.sp else 15.sp,
                fontWeight = if (primary) FontWeight.Bold else null,
                color = if (primary) AppPalette.White else colors.secondaryText,
            ),
        )
    }
}
