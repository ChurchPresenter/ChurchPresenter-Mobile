package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_expand_more_outlined
import com.church.presenter.churchpresentermobile.icons.ic_open_in_new_outlined
import com.church.presenter.churchpresentermobile.icons.ic_refresh_outlined
import com.church.presenter.churchpresentermobile.model.BLOG_PAGE_SIZE
import com.church.presenter.churchpresentermobile.model.BlogCategory
import com.church.presenter.churchpresentermobile.model.BlogIndex
import com.church.presenter.churchpresentermobile.model.BlogPost
import com.church.presenter.churchpresentermobile.model.TutorialCategory
import com.church.presenter.churchpresentermobile.model.TutorialVideo
import com.church.presenter.churchpresentermobile.model.blogPage
import com.church.presenter.churchpresentermobile.model.blogPageUrl
import com.church.presenter.churchpresentermobile.model.dayLabel
import com.church.presenter.churchpresentermobile.model.searchPosts
import com.church.presenter.churchpresentermobile.model.searchTutorials
import com.church.presenter.churchpresentermobile.model.siteLanguage
import com.church.presenter.churchpresentermobile.network.ApiConstants
import com.church.presenter.churchpresentermobile.network.LearnService
import com.church.presenter.churchpresentermobile.openUrl
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.learn_all_posts
import com.church.presenter.churchpresentermobile.strings.learn_all_videos
import com.church.presenter.churchpresentermobile.strings.learn_blog_all
import com.church.presenter.churchpresentermobile.strings.learn_load_failed
import com.church.presenter.churchpresentermobile.strings.learn_load_more
import com.church.presenter.churchpresentermobile.strings.learn_note
import com.church.presenter.churchpresentermobile.strings.learn_retry
import com.church.presenter.churchpresentermobile.strings.learn_search_placeholder
import com.church.presenter.churchpresentermobile.strings.learn_site_language
import com.church.presenter.churchpresentermobile.strings.learn_tab_blog
import com.church.presenter.churchpresentermobile.strings.learn_tab_tutorials
import com.church.presenter.churchpresentermobile.strings.library_no_results
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.LearnViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Settings → Tutorials & blog: the website's tutorial videos and blog posts, in
 * the language the app is showing, English where the site does not have it.
 *
 * Tapping a video opens it on YouTube, a post opens its page. When the lists
 * cannot be read — offline, or the site is down — the links to the channel and
 * the blog still work, so the page is never a dead end.
 *
 * @param service Where the lists come from; a test passes one answered without a network.
 * @param onOpen Opens a link; a test records it instead of leaving the app.
 */
@Composable
internal fun LearnSection(
    service: () -> LearnService = { LearnService() },
    onOpen: (String) -> Unit = ::openUrl,
) {
    // The language the app's own words are in, not the device's: on iOS the two can differ,
    // and the lists should read like the page around them.
    val language = siteLanguage(stringResource(Res.string.learn_site_language))
    val vm: LearnViewModel = viewModel(key = "learn_$language") { LearnViewModel(language, service()) }
    val tutorials by vm.tutorials.collectAsState()
    val blog by vm.blog.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val failed by vm.failed.collectAsState()
    var showsBlog by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var blogCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var blogShown by rememberSaveable { mutableIntStateOf(BLOG_PAGE_SIZE) }

    LearnContent(
        showsBlog = showsBlog,
        tutorials = tutorials,
        blog = blog,
        query = query,
        blogCategory = blogCategory,
        blogShown = blogShown,
        isLoading = isLoading,
        failed = failed,
        onShowBlog = { showsBlog = it },
        onQuery = {
            query = it
            blogShown = BLOG_PAGE_SIZE
        },
        onBlogCategory = {
            blogCategory = it
            blogShown = BLOG_PAGE_SIZE
        },
        onLoadMore = { blogShown += BLOG_PAGE_SIZE },
        onRetry = vm::load,
        onOpen = onOpen,
        blogUrl = blogPageUrl(language, ApiConstants.WEBSITE_URL),
    )
}

/** The page from plain values — `internal` so a test can frame each state without a network. */
@Composable
internal fun LearnContent(
    /** The blog half rather than the tutorials. */
    showsBlog: Boolean,
    tutorials: List<TutorialCategory>,
    blog: BlogIndex,
    /** What is searched for, in whichever half is showing; the other half keeps it. */
    query: String,
    /** The tag the blog is filtered to, or null for every post. */
    blogCategory: String?,
    /** How many of the matching posts are listed; Load more adds a page. */
    blogShown: Int,
    isLoading: Boolean,
    failed: Boolean,
    onShowBlog: (Boolean) -> Unit,
    onQuery: (String) -> Unit,
    onBlogCategory: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (String) -> Unit,
    blogUrl: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag(UiTags.SETTINGS_LEARN_SECTION),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing20),
    ) {
        // The site covers the desktop app as much as this one, and a volunteer looking for
        // help with the phone should know a video about the computer is not a wrong turn.
        Text(
            text = stringResource(Res.string.learn_note),
            color = LocalAppColors.current.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.LEARN_NOTE),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            FilterChip(
                label = stringResource(Res.string.learn_tab_tutorials),
                selected = !showsBlog,
                onSelectedChange = { onShowBlog(false) },
                modifier = Modifier.testTag(UiTags.LEARN_TAB_TUTORIALS),
            )
            FilterChip(
                label = stringResource(Res.string.learn_tab_blog),
                selected = showsBlog,
                onSelectedChange = { onShowBlog(true) },
                modifier = Modifier.testTag(UiTags.LEARN_TAB_BLOG),
            )
        }
        if (tutorials.isNotEmpty() || blog.posts.isNotEmpty()) {
            SearchField(
                query = query,
                onQueryChange = onQuery,
                placeholder = stringResource(Res.string.learn_search_placeholder),
                clearContentDescription = stringResource(Res.string.action_clear),
                modifier = Modifier.testTag(UiTags.LEARN_SEARCH),
            )
        }
        val shownEmpty = if (showsBlog) blog.posts.isEmpty() else tutorials.isEmpty()
        if (isLoading && shownEmpty) {
            ProgressSpinner(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                size = SpinnerSize.Regular,
            )
        }
        if (failed && !isLoading) LoadFailed(onRetry)
        if (!showsBlog) {
            TutorialList(tutorials, query, onOpen)
            StandardButton(
                text = stringResource(Res.string.learn_all_videos),
                onClick = { onOpen(ApiConstants.YOUTUBE_CHANNEL_URL) },
                modifier = Modifier.testTag(UiTags.LEARN_ALL_VIDEOS),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_open_in_new_outlined),
            )
        } else {
            BlogList(blog, query, blogCategory, blogShown, onBlogCategory, onLoadMore, onOpen)
            StandardButton(
                text = stringResource(Res.string.learn_all_posts),
                onClick = { onOpen(blogUrl) },
                modifier = Modifier.testTag(UiTags.LEARN_ALL_POSTS),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_open_in_new_outlined),
            )
        }
    }
}

@Composable
private fun LoadFailed(onRetry: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        modifier = Modifier.testTag(UiTags.LEARN_FAILED),
    ) {
        Text(
            text = stringResource(Res.string.learn_load_failed),
            color = colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.weight(1f),
        )
        StandardButton(
            text = stringResource(Res.string.learn_retry),
            onClick = onRetry,
            modifier = Modifier.testTag(UiTags.LEARN_RETRY),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
            icon = vectorResource(IconsRes.drawable.ic_refresh_outlined),
        )
    }
}

@Composable
private fun NoResults() {
    Text(
        text = stringResource(Res.string.library_no_results),
        color = LocalAppColors.current.muted,
        style = AppTheme.typography.caption,
        modifier = Modifier.testTag(UiTags.LEARN_NO_RESULTS),
    )
}

@Composable
private fun TutorialList(tutorials: List<TutorialCategory>, query: String, onOpen: (String) -> Unit) {
    val found = remember(tutorials, query) { searchTutorials(tutorials, query) }
    if (found.isEmpty() && tutorials.isNotEmpty()) NoResults()
    found.forEach { category -> TutorialGroup(category, onOpen) }
}

@Composable
private fun TutorialGroup(category: TutorialCategory, onOpen: (String) -> Unit) {
    Column {
        GroupLabel(category.title)
        LookCard {
            category.videos.forEachIndexed { i, video ->
                if (i > 0) HorizontalDivider()
                VideoRow(video, onOpen)
            }
        }
    }
}

@Composable
private fun VideoRow(video: TutorialVideo, onOpen: (String) -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.learnVideo(video.key))
            .clickable { onOpen(video.watchUrl) }
            .padding(vertical = AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            imageLoader = learnImageLoader(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(112.dp).aspectRatio(THUMBNAIL_ASPECT).clip(AppTheme.shapes.radius08),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04)) {
            Text(
                text = video.title,
                color = colors.text,
                style = AppTheme.typography.bodyMediumSemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (video.description.isNotBlank()) {
                Text(
                    text = video.description,
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The blog's category filter, its posts a page at a time, and Load more while any remain. */
@Composable
private fun BlogList(
    blog: BlogIndex,
    query: String,
    category: String?,
    shown: Int,
    onCategory: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (String) -> Unit,
) {
    if (blog.posts.isEmpty()) return
    val labels = remember(blog.categories) { blog.categories.associate { it.key to it.label } }
    val found = remember(blog, query) { searchPosts(blog, query) }
    val (page, hasMore) = blogPage(found, category, shown)
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
        if (blog.categories.isNotEmpty()) CategoryChips(blog.categories, category, onCategory)
        if (page.isEmpty()) {
            NoResults()
        } else {
            LookCard {
                page.forEachIndexed { i, post ->
                    if (i > 0) HorizontalDivider()
                    PostRow(post, post.tags.mapNotNull(labels::get), onOpen)
                }
            }
        }
        if (hasMore) {
            StandardButton(
                text = stringResource(Res.string.learn_load_more),
                onClick = onLoadMore,
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag(UiTags.LEARN_LOAD_MORE),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_expand_more_outlined),
            )
        }
    }
}

@Composable
private fun CategoryChips(categories: List<BlogCategory>, selected: String?, onSelect: (String?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        FilterChip(
            label = stringResource(Res.string.learn_blog_all),
            selected = selected == null,
            onSelectedChange = { onSelect(null) },
            modifier = Modifier.testTag(UiTags.learnCategory(null)),
        )
        categories.forEach { category ->
            FilterChip(
                label = category.label,
                selected = selected == category.key,
                onSelectedChange = { onSelect(category.key) },
                modifier = Modifier.testTag(UiTags.learnCategory(category.key)),
            )
        }
    }
}

@Composable
private fun PostRow(post: BlogPost, categories: List<String>, onOpen: (String) -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.learnPost(post.slug))
            .clickable { onOpen(post.url) }
            .padding(vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        post.image?.let { image ->
            AsyncImage(
                model = image,
                imageLoader = learnImageLoader(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(112.dp).aspectRatio(THUMBNAIL_ASPECT).clip(AppTheme.shapes.radius08),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04)) {
            Text(
                text = (listOf(post.dayLabel()) + categories).joinToString(" · "),
                color = colors.muted,
                style = AppTheme.typography.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = post.title,
                color = colors.text,
                style = AppTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (post.description.isNotBlank()) {
                Text(
                    text = post.description,
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Blog pictures and YouTube's medium thumbnails are both 16:9. */
private const val THUMBNAIL_ASPECT = 16f / 9f

/**
 * The loader the page's pictures come through: Coil's shared one, unless a test supplies
 * one that never touches the network — the thumbnails are on YouTube and the website, and
 * a screenshot must not depend on either answering.
 */
internal val LocalLearnImageLoader = staticCompositionLocalOf<ImageLoader?> { null }

@Composable
private fun learnImageLoader(): ImageLoader =
    LocalLearnImageLoader.current ?: SingletonImageLoader.get(LocalPlatformContext.current)
