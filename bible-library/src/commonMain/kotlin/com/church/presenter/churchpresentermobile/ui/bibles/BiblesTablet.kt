package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleSource
import com.church.presenter.churchpresentermobile.bibleimport.catalog.CatalogBible
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back
import com.church.presenter.churchpresentermobile.icons.ic_description_outlined
import com.church.presenter.churchpresentermobile.icons.ic_download
import com.church.presenter.churchpresentermobile.icons.ic_language_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.bible_catalog_license_field_copyright
import com.church.presenter.churchpresentermobile.strings.bible_catalog_license_unknown
import com.church.presenter.churchpresentermobile.strings.bibles_detail_empty_body
import com.church.presenter.churchpresentermobile.strings.bibles_detail_empty_title
import com.church.presenter.churchpresentermobile.strings.bibles_field_format
import com.church.presenter.churchpresentermobile.strings.bibles_field_language
import com.church.presenter.churchpresentermobile.strings.bibles_field_source
import com.church.presenter.churchpresentermobile.strings.bibles_get
import com.church.presenter.churchpresentermobile.strings.bibles_nav_convert
import com.church.presenter.churchpresentermobile.strings.bibles_nav_installed
import com.church.presenter.churchpresentermobile.strings.bibles_row_get
import com.church.presenter.churchpresentermobile.strings.bibles_source_converts
import com.church.presenter.churchpresentermobile.strings.bibles_sources
import com.church.presenter.churchpresentermobile.strings.bibles_storage
import com.church.presenter.churchpresentermobile.strings.bibles_storage_used
import com.church.presenter.churchpresentermobile.strings.bibles_title
import com.church.presenter.churchpresentermobile.strings.cd_back
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.BibleChoiceViewModel
import com.church.presenter.churchpresentermobile.viewmodel.CatalogRow
import com.church.presenter.churchpresentermobile.viewmodel.ConvertBibleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.GetBiblesViewModel
import com.church.presenter.churchpresentermobile.viewmodel.RowStatus
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Design 5a: navigation and sources on the left, the catalogue in the middle, and the chosen
 * translation — with its live install steps — on the right.
 */
@Composable
internal fun BiblesTablet(
    page: BiblesPage,
    onPage: (BiblesPage) -> Unit,
    getVm: GetBiblesViewModel,
    convertVm: ConvertBibleViewModel,
    choiceVm: BibleChoiceViewModel,
    onClose: () -> Unit,
    onOpenedBible: () -> Unit,
) {
    val ui = catalogUi(getVm)
    Row(Modifier.fillMaxSize().statusBarsPadding()) {
        TabletNav(page, onPage, ui, getVm, choiceVm, onClose)
        VerticalDivider(fullHeight = true)
        when (page) {
            BiblesPage.GET -> TabletCatalog(ui, getVm, onOpenedBible)
            BiblesPage.CONVERT -> Box(Modifier.weight(1f)) { ConvertPane(convertVm, onClose, onOpenedBible) }
            BiblesPage.INSTALLED -> Box(Modifier.weight(1f)) { InstalledPane(choiceVm) }
        }
    }
}

@Composable
private fun TabletNav(
    page: BiblesPage,
    onPage: (BiblesPage) -> Unit,
    ui: CatalogUi,
    getVm: GetBiblesViewModel,
    choiceVm: BibleChoiceViewModel,
    onClose: () -> Unit,
) {
    val colors = LocalAppColors.current
    val installed by choiceVm.installed.collectAsState()
    Column(Modifier.width(TABLET_NAV_WIDTH).fillMaxHeight()) {
        Column(
            Modifier.padding(
                start = AppTheme.spacing.spacing24,
                end = AppTheme.spacing.spacing24,
                top = AppTheme.spacing.spacing24,
                bottom = AppTheme.spacing.spacing20,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            ) {
                IconButton(
                    icon = vectorResource(IconsRes.drawable.ic_arrow_back),
                    contentDescription = stringResource(Res.string.cd_back),
                    onClick = onClose,
                    modifier = Modifier.testTag(BiblesTags.CATALOG_BACK),
                    style = IconButtonStyle.Accent,
                )
                Text(
                    stringResource(Res.string.bibles_title),
                    color = colors.text,
                    style = AppTheme.typography.displaySmall,
                )
            }
            Text(
                installedSummary(choiceVm, getVm),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing10),
            )
        }
        HorizontalDivider()
        Column(
            Modifier.padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing16),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04),
        ) {
            NavItem(
                vectorResource(IconsRes.drawable.ic_menu_book_outlined),
                stringResource(Res.string.bibles_nav_installed),
                installed.size.toString(),
                page == BiblesPage.INSTALLED,
                BiblesTags.NAV_INSTALLED,
            ) { onPage(BiblesPage.INSTALLED) }
            NavItem(
                vectorResource(IconsRes.drawable.ic_language_outlined),
                stringResource(Res.string.bibles_get),
                null,
                page == BiblesPage.GET,
                BiblesTags.NAV_GET,
            ) { onPage(BiblesPage.GET) }
            NavItem(
                vectorResource(IconsRes.drawable.ic_description_outlined),
                stringResource(Res.string.bibles_nav_convert),
                null,
                page == BiblesPage.CONVERT,
                BiblesTags.NAV_CONVERT,
            ) { onPage(BiblesPage.CONVERT) }
        }
        Overline(
            stringResource(Res.string.bibles_sources),
            Modifier.padding(
                start = AppTheme.spacing.spacing28,
                top = AppTheme.spacing.spacing16,
                bottom = AppTheme.spacing.spacing12,
            ),
        )
        Column(
            Modifier.padding(horizontal = AppTheme.spacing.spacing16),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        ) {
            BibleSource.entries.forEach { source ->
                SourceCard(source, ui.snapshot.count(source), page == BiblesPage.GET && ui.filter.source == source) {
                    onPage(BiblesPage.GET)
                    getVm.setSource(if (ui.filter.source == source) null else source)
                }
            }
        }
        Box(Modifier.weight(1f))
        StorageCard(installed.sumOf { it.sizeBytes })
    }
}

private val TABLET_NAV_WIDTH = 290.dp
private val TABLET_CATALOG_WIDTH = 470.dp

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    count: String?,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = LocalAppColors.current
    Row(
        Modifier
            .testTag(tag)
            .semantics { selected = active }
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius12)
            .background(if (active) colors.bibleChosenFill else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) colors.accent else colors.muted,
            modifier = Modifier.size(19.dp),
        )
        Text(
            label,
            color = if (active) colors.accent else colors.secondary,
            style = if (active) AppTheme.typography.labelLarge else AppTheme.typography.labelLargeMedium,
            modifier = Modifier.weight(1f),
        )
        if (count != null) Text(count, color = colors.muted, style = AppTheme.typography.labelSmall)
    }
}

@Composable
private fun SourceCard(source: BibleSource, count: Int, active: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val hue = colors.hueOf(source)
    val shape = AppTheme.shapes.radius12
    Row(
        Modifier
            .testTag(BiblesTags.source("card_${source.name}"))
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) hue.tint else colors.bibleCardFill)
            .border(1.dp, if (active) hue.edge else colors.bibleCardEdge, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Box(Modifier.size(9.dp).clip(AppTheme.shapes.full).background(hue.fg))
        Column(Modifier.weight(1f)) {
            Text(source.label, color = colors.text, style = AppTheme.typography.bodyMediumSemiBold)
            Text(
                stringResource(Res.string.bibles_source_converts, source.format.label),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
            )
        }
        Text(grouped(count), color = colors.muted, style = AppTheme.typography.labelSmall)
    }
}

/** How much the Bibles on this device take up. Text only: the platform gives no budget to draw a bar against. */
@Composable
private fun StorageCard(bytes: Long) {
    val colors = LocalAppColors.current
    BiblesCard(Modifier.padding(AppTheme.spacing.spacing16).fillMaxWidth(), radius = AppTheme.radius.radius12) {
        Column(Modifier.padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12)) {
            Text(
                stringResource(Res.string.bibles_storage),
                color = colors.secondary,
                style = AppTheme.typography.labelSmall,
            )
            Text(
                stringResource(Res.string.bibles_storage_used, sizeLabel(bytes)),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing08),
            )
        }
    }
}

@Composable
private fun TabletCatalog(ui: CatalogUi, vm: GetBiblesViewModel, onOpenedBible: () -> Unit) {
    val colors = LocalAppColors.current
    var picking by remember { mutableStateOf(false) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    val sheetKey by vm.sheet.key.collectAsState()
    val installs by vm.installs.collectAsState()
    // A row just confirmed for install is the one the detail pane follows.
    val shownKey = sheetKey ?: selectedKey
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(TABLET_CATALOG_WIDTH).fillMaxHeight()) {
            Column(
                Modifier.padding(
                    start = AppTheme.spacing.spacing24,
                    end = AppTheme.spacing.spacing24,
                    top = AppTheme.spacing.spacing20,
                    bottom = AppTheme.spacing.spacing16,
                ),
            ) {
                SourceTabs(ui.filter.source, vm::setSource)
                Box(Modifier.height(12.dp))
                SearchField(
                    query = ui.filter.query,
                    onQueryChange = vm::setQuery,
                    placeholder = countedSearchPlaceholder(ui.view),
                    clearContentDescription = stringResource(Res.string.action_clear),
                    modifier = Modifier.testTag(BiblesTags.CATALOG_SEARCH),
                )
                Box(Modifier.height(12.dp))
                Box {
                    LanguageButton(ui.view, ui.filter.language, open = picking, height = 44) { picking = !picking }
                    if (picking) {
                        Popup(onDismissRequest = { picking = false }, properties = PopupProperties(focusable = true)) {
                            Box(
                                Modifier
                                    .padding(top = AppTheme.spacing.spacing52)
                                    .width(TABLET_CATALOG_WIDTH - 44.dp)
                                    .height(LANGUAGE_DROPDOWN_HEIGHT)
                                    .clip(AppTheme.shapes.radius16)
                                    .background(colors.sheetBackground)
                                    .border(1.dp, colors.bibleCardEdge, AppTheme.shapes.radius16)
                                    .padding(AppTheme.spacing.spacing10),
                            ) {
                                LanguagePicker(
                                    ui.view,
                                    ui.filter.language,
                                    onPick = {
                                        vm.setLanguage(it)
                                        picking = false
                                    },
                                    onDone = null,
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            CatalogList(
                ui,
                CatalogActions(
                    vm::setSource,
                    vm::setQuery,
                    vm::setLanguage,
                    { row ->
                        selectedKey = row.bible.key
                        vm.sheet.hide()
                    },
                ) { vm.load(refresh = true) },
                Modifier.weight(1f),
                horizontalPadding = 22,
            )
        }
        VerticalDivider(fullHeight = true)
        Box(Modifier.weight(1f).fillMaxHeight()) {
            val install = shownKey?.let { installs[it] }
            val row = shownKey?.let { key -> ui.view.rows.firstOrNull { it.bible.key == key } }
            when {
                install != null -> InstallView(
                    install,
                    installActions(vm.sheet, install.bible.key, onOpenedBible),
                    Modifier.verticalScroll(rememberScrollState()).padding(AppTheme.spacing.spacing28),
                )
                row != null -> CatalogDetail(row) { vm.onRowTapped(row) }
                else -> DetailEmpty()
            }
        }
    }
}

private val LANGUAGE_DROPDOWN_HEIGHT = 360.dp

/** The chosen translation before it is installed: what it is, and the button that gets it. */
@Composable
private fun CatalogDetail(row: CatalogRow, onGet: () -> Unit) {
    val colors = LocalAppColors.current
    val bible: CatalogBible = row.bible
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppTheme.spacing.spacing28)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            TestamentTile(bible.testament, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    bible.displayName,
                    color = colors.text,
                    style = AppTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier.padding(top = AppTheme.spacing.spacing08),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
                ) {
                    Text(bible.languageLabel, color = colors.muted, style = AppTheme.typography.caption)
                    Tag(bible.source.format.label, allCaps = false)
                }
            }
        }
        FactRows(
            listOf(
                stringResource(Res.string.bibles_field_language) to { FactValue(bible.languageLabel) },
                stringResource(Res.string.bibles_field_source) to { FactValue(bible.source.label) },
                stringResource(Res.string.bibles_field_format) to { Tag(bible.source.format.label, allCaps = false) },
                stringResource(Res.string.bible_catalog_license_field_copyright) to {
                    FactValue(bible.copyright.ifBlank { stringResource(Res.string.bible_catalog_license_unknown) })
                },
            ),
            Modifier.padding(top = AppTheme.spacing.spacing24),
        )
        if (row.status == RowStatus.Available) {
            StandardButton(
                text = if (bible.sizeBytes > 0) {
                    "${stringResource(Res.string.bibles_row_get)} · ${sizeLabel(bible.sizeBytes)}"
                } else {
                    stringResource(Res.string.bibles_row_get)
                },
                onClick = onGet,
                modifier = Modifier.padding(
                    top = AppTheme.spacing.spacing24,
                ).fillMaxWidth().testTag(BiblesTags.rowAction("detail")),
                icon = vectorResource(IconsRes.drawable.ic_download),
            )
        }
    }
}

@Composable
private fun DetailEmpty() {
    val colors = LocalAppColors.current
    Column(
        Modifier.testTag(BiblesTags.DETAIL_EMPTY).fillMaxSize().padding(AppTheme.spacing.spacing32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.bibles_detail_empty_title),
            color = colors.text,
            style = AppTheme.typography.labelLarge,
        )
        Text(
            stringResource(Res.string.bibles_detail_empty_body),
            color = colors.muted,
            style = AppTheme.typography.caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing08),
        )
    }
}
