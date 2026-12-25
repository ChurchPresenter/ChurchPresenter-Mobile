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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_expand_more_outlined
import com.church.presenter.churchpresentermobile.model.BlogCategory
import com.church.presenter.churchpresentermobile.model.BlogIndex
import com.church.presenter.churchpresentermobile.model.BlogPost
import com.church.presenter.churchpresentermobile.model.blogPage
import com.church.presenter.churchpresentermobile.model.dayLabel
import com.church.presenter.churchpresentermobile.model.searchPosts
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.learn_blog_all
import com.church.presenter.churchpresentermobile.strings.learn_load_more
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The blog's category filter, its posts a page at a time, and Load more while any remain. */
@Composable
internal fun BlogList(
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
