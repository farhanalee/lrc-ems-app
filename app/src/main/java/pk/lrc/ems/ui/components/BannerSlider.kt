package pk.lrc.ems.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import pk.lrc.ems.R
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.Banner
import pk.lrc.ems.ui.theme.Ems

/** Cache so switching tabs does not reload banners every time. */
private val bannerCache = mutableMapOf<String, List<Banner>>()
private var cachedInterval = 4

/**
 * Banner slider. Images come from admin/app-banners.php on the portal,
 * so they can be changed from the web without updating the app.
 */
@Composable
fun BannerSlider(
    placement: String,
    modifier: Modifier = Modifier,
    refreshKey: Int = 0,
) {
    var banners by remember(placement) { mutableStateOf(bannerCache[placement] ?: emptyList()) }
    var interval by remember { mutableStateOf(cachedInterval) }

    LaunchedEffect(placement, refreshKey) {
        try {
            val (seconds, fresh) = Api.banners(placement)
            bannerCache[placement] = fresh
            cachedInterval = seconds
            banners = fresh
            interval = seconds
        } catch (e: Exception) {
            // keep whatever we had - the default slide is shown when empty
        }
    }

    val count = if (banners.isEmpty()) 1 else banners.size
    val pagerState = rememberPagerState(pageCount = { count })
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(count, pagerState, interval) {
        if (count <= 1) return@LaunchedEffect
        while (true) {
            delay(interval * 1000L)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % count)
            }
        }
    }

    Column(modifier.fillMaxWidth().animateContentSize()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 0.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val shape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .shadow(14.dp, shape, spotColor = Color(0x40102A6B))
                    .clip(shape)
                    .background(Ems.HeroBrush)
            ) {
                val b = banners.getOrNull(page)
                if (b == null) {
                    DefaultSlide()
                } else {
                    SubcomposeAsyncImage(
                        model = b.image,
                        contentDescription = b.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (b.link.isNotBlank()) Modifier.clickable { runCatching { uriHandler.openUri(b.link) } } else Modifier),
                        loading = { Box(Modifier.fillMaxSize().background(Ems.HeroBrush)) },
                        error = { DefaultSlide() },
                    )
                    if (b.title.isNotBlank() || b.subtitle.isNotBlank()) {
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000))))
                                .padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 14.dp)
                        ) {
                            if (b.title.isNotBlank()) Text(b.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (b.subtitle.isNotBlank()) Text(b.subtitle, color = Color(0xE6FFFFFF), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        if (count > 1) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(count) { i ->
                    val selected = pagerState.currentPage == i
                    val w by animateDpAsState(if (selected) 22.dp else 7.dp, label = "dot")
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(w)
                            .clip(CircleShape)
                            .background(if (selected) Ems.Blue else Color(0xFFC7D2E3))
                    )
                }
            }
        }
    }
}

/** Built-in slide shown until banners are added on the web. */
@Composable
private fun DefaultSlide() {
    Box(Modifier.fillMaxSize().background(Ems.HeroBrush)) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 0.dp)
                .size(190.dp)
                .border(30.dp, Color(0x12FFFFFF), CircleShape)
        )
        Row(
            Modifier.align(Alignment.CenterStart).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.lrc_logo),
                contentDescription = null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(5.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text("LRC (Private) Ltd.", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text("Employee & Vehicle Management", color = Color(0xFFC4D6FF), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0x334FE0A8)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Link Road Company", color = Ems.Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
