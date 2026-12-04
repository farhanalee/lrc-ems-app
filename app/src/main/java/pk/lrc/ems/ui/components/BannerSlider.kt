package pk.lrc.ems.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import pk.lrc.ems.R
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.Banner
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay
import kotlin.math.abs

/** Cache so switching screens does not reload banners every time. */
private val bannerCache = mutableMapOf<String, List<Banner>>()
private var cachedInterval = 4

/** How far a page is from the centre (0 = centred, 1 = one page away). Signed. */
private fun PagerState.offsetFor(page: Int): Float = (currentPage - page) + currentPageOffsetFraction

/**
 * Smooth clay banner carousel.
 * - Loops forever in one direction (no jump back from the last to the first banner).
 * - Eased slide (900 ms), neighbours peek in, scale down and fade; image has a soft parallax.
 * - Pauses while the user swipes, continues afterwards.
 * Images come from admin/app-banners.php on the portal.
 */
@Composable
fun BannerSlider(
    placement: String,
    modifier: Modifier = Modifier,
    refreshKey: Int = 0,
) {
    var banners by remember(placement) { mutableStateOf(bannerCache[placement] ?: emptyList()) }
    var interval by remember { mutableIntStateOf(cachedInterval) }

    LaunchedEffect(placement, refreshKey) {
        try {
            val (seconds, fresh) = Api.banners(placement)
            bannerCache[placement] = fresh
            cachedInterval = seconds
            if (fresh != banners) banners = fresh
            interval = seconds
        } catch (e: Exception) {
            // keep what we have - the built-in slide is shown when empty
        }
    }

    val count = if (banners.isEmpty()) 1 else banners.size
    val uriHandler = LocalUriHandler.current

    key(count) {
        val looping = count > 1
        val start = if (looping) (Int.MAX_VALUE / 2).let { it - it % count } else 0
        val pagerState = rememberPagerState(initialPage = start, pageCount = { if (looping) Int.MAX_VALUE else 1 })
        val dragged by pagerState.interactionSource.collectIsDraggedAsState()

        LaunchedEffect(looping, dragged, interval) {
            if (!looping || dragged) return@LaunchedEffect
            while (true) {
                delay(interval * 1000L)
                pagerState.animateScrollToPage(
                    pagerState.currentPage + 1,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                )
            }
        }

        Column(modifier.fillMaxWidth()) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = if (looping) 18.dp else 4.dp),
                pageSpacing = 10.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val index = Math.floorMod(page, count)
                val b = banners.getOrNull(index)
                Box(
                    Modifier
                        .graphicsLayer {
                            val off = abs(pagerState.offsetFor(page)).coerceIn(0f, 1f)
                            val s = lerp(1f, 0.88f, off)
                            scaleX = s
                            scaleY = s
                            alpha = lerp(1f, 0.6f, off)
                        }
                        .padding(vertical = 10.dp)
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clay(Ems.Blue, 30.dp, depth = 14.dp, brush = Ems.HeroBrush)
                ) {
                    if (b == null) {
                        DefaultSlide()
                    } else {
                        SubcomposeAsyncImage(
                            model = b.image,
                            contentDescription = b.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // parallax: the photo moves slower than the card
                                    val off = pagerState.offsetFor(page).coerceIn(-1f, 1f)
                                    translationX = off * size.width * 0.18f
                                    scaleX = 1.2f
                                    scaleY = 1.2f
                                }
                                .then(if (b.link.isNotBlank()) Modifier.clickable { runCatching { uriHandler.openUri(b.link) } } else Modifier),
                            loading = { Box(Modifier.fillMaxSize().background(Ems.HeroBrush)) },
                            error = { DefaultSlide() },
                        )
                        if (b.title.isNotBlank() || b.subtitle.isNotBlank()) {
                            Column(
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xA6141A45))))
                                    .graphicsLayer {
                                        val off = abs(pagerState.offsetFor(page)).coerceIn(0f, 1f)
                                        alpha = 1f - off
                                        translationY = off * 40f
                                    }
                                    .padding(start = 18.dp, end = 18.dp, top = 34.dp, bottom = 16.dp)
                            ) {
                                if (b.title.isNotBlank()) Text(b.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (b.subtitle.isNotBlank()) Text(b.subtitle, color = Color(0xE6FFFFFF), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (looping) {
                Spacer(Modifier.height(6.dp))
                val selected = Math.floorMod(pagerState.currentPage, count)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    repeat(count) { i ->
                        val on = selected == i
                        val w by animateDpAsState(if (on) 26.dp else 9.dp, spring(dampingRatio = 0.6f, stiffness = 300f), label = "dot")
                        val c by animateColorAsState(if (on) Ems.Blue else Color(0xFFD3D9F2), tween(400), label = "dotc")
                        Box(
                            Modifier
                                .padding(horizontal = 4.dp)
                                .height(9.dp)
                                .width(w)
                                .clay(c, 5.dp, depth = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Built-in slide shown until banners are added on the web. */
@Composable
private fun DefaultSlide() {
    Box(Modifier.fillMaxSize().background(Ems.HeroBrush)) {
        ClayBubbles()
        Row(
            Modifier.align(Alignment.CenterStart).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(70.dp).clay(Color.White, 24.dp, depth = 10.dp).padding(8.dp)) {
                Image(painter = painterResource(R.drawable.lrc_logo), contentDescription = null, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("LRC (Private) Ltd.", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text("Employee & Vehicle Management", color = Color(0xFFE2E8FF), fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.clay(Color(0xFF9CF2D2), 50.dp, depth = 4.dp).padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Text("Link Road Company", color = Color(0xFF0E6B4C), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
