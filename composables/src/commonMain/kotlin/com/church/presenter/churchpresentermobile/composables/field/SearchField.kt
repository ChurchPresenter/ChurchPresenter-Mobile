package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_filter_list
import com.church.presenter.churchpresentermobile.icons.ic_search_outlined
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/** The search spinner wins; then clear once there is text; then the filter button if there is one. */
internal fun searchTrailing(query: String, enabled: Boolean, loading: Boolean, hasFilter: Boolean): SearchTrailing? =
    when {
        loading -> SearchTrailing.Spinner
        query.isNotEmpty() && enabled -> SearchTrailing.Clear
        hasFilter && enabled -> SearchTrailing.Filter
        else -> null
    }

/**
 * The Text field board's search variant: a search icon, no label, and a clear button once
 * there is text.
 *
 * @param query the text searched for.
 * @param onQueryChange called with the new text as it is typed, and with "" by clear.
 * @param placeholder shown while [query] is empty: "Search songs".
 * @param clearContentDescription what a screen reader says for the clear button.
 * @param modifier applied to the field.
 * @param interactionSource drives the hover and focus looks.
 * @param enabled whether the field takes input.
 * @param loading an 18dp spinner at the end while the search runs.
 * @param onFilter shows a filter button at the end while the field is empty.
 * @param filterContentDescription what a screen reader says for the filter button.
 * @param noResults the helper line when nothing matches: "No songs match “gr”".
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    loading: Boolean = false,
    onFilter: (() -> Unit)? = null,
    filterContentDescription: String? = null,
    noResults: String? = null,
) {
    val clear = vectorResource(IconsRes.drawable.ic_close)
    FieldLayout(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        label = null,
        placeholder = placeholder,
        leading = { FieldLeadingIcon(vectorResource(IconsRes.drawable.ic_search_outlined)) },
        trailing = searchTrailing(query, enabled, loading, onFilter != null)?.let { part ->
            {
                when (part) {
                    SearchTrailing.Spinner ->
                        Spinner(AppTheme.colors.accent, MobileFieldDefaults.SearchSpinner, description = null)
                    SearchTrailing.Clear ->
                        FieldIconButton(clear, clearContentDescription, onClick = { onQueryChange("") })
                    SearchTrailing.Filter -> FieldIconButton(
                        icon = vectorResource(IconsRes.drawable.ic_filter_list),
                        contentDescription = filterContentDescription.orEmpty(),
                        onClick = { onFilter?.invoke() },
                    )
                }
            }
        },
        helper = noResults,
        error = null,
        warning = null,
        readOnly = false,
        enabled = enabled,
        multiline = false,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        visualTransformation = VisualTransformation.None,
        interactionSource = interactionSource,
    )
}
