#!/usr/bin/env python3
# MiniM OS 1.2: "MiniM" tab in the widget picker (phone / single-pane layout)
import sys, os
L = os.environ.get('MINIM_L') or os.path.expanduser('~/android/lineage')
p = L + '/packages/apps/Launcher3/modules/widgetpicker/src/com/android/launcher3/widgetpicker/ui/fullcatalog/screens/landing/LandingScreenSinglePane.kt'
s = open(p).read()
if 'MINIM_WIDGET_PACKAGES' in s:
    print('  (already patched)'); sys.exit(0)
pairs = [
("import androidx.compose.material.icons.filled.Person\n",
 "import androidx.compose.material.icons.filled.Home\nimport androidx.compose.material.icons.filled.Person\n"),
("""    val hasWorkProfile = remember(browseWidgetsState) { browseWidgetsState.workProfile != null }
""",
"""    val hasWorkProfile = remember(browseWidgetsState) { browseWidgetsState.workProfile != null }

    // MiniM OS: an extra "MiniM" tab (last) that lists only MiniM's own widgets.
    val minimPage =
        if (hasWorkProfile) TABS_COUNT_WITH_WORK_PROFILE else TABS_COUNT_WITHOUT_WORK_PROFILE
    val minimApps =
        remember(browseWidgetsState) {
            browseWidgetsState.personalWidgetApps.filter {
                it.id.packageName in MINIM_WIDGET_PACKAGES
            }
        }
"""),
("""                if (hasWorkProfile) {
                    TABS_COUNT_WITH_WORK_PROFILE
                } else {
                    TABS_COUNT_WITHOUT_WORK_PROFILE
                }""",
"""                if (hasWorkProfile) {
                    TABS_COUNT_WITH_WORK_PROFILE + 1
                } else {
                    TABS_COUNT_WITHOUT_WORK_PROFILE + 1
                }"""),
("""                workUserProfile = browseWidgetsState.workProfile,
                pagerState = pagerState,
            )""",
"""                workUserProfile = browseWidgetsState.workProfile,
                pagerState = pagerState,
                minimPage = minimPage,
            )"""),
("""            ) { pageIndex ->
                when (pageIndex) {
""",
"""            ) { pageIndex ->
                when (pageIndex) {
                    minimPage -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WidgetAppsList(
                                modifier = Modifier.fillMaxSize(),
                                widgetApps = minimApps,
                                selectedWidgetAppId = selectedPersonalWidgetAppId,
                                widgetAppHeaderStyle = WidgetAppHeaderStyle.EXPANDABLE,
                                headerDescriptionStyle = AppHeaderDescriptionStyle.WIDGETS_COUNT,
                                onWidgetAppClick = { widgetApp ->
                                    onPersonalWidgetAppToggle(widgetApp.id)
                                },
                                appIcons = widgetAppIconsState.icons,
                                widgetPreviews = personalWidgetPreviewsState.previews,
                                widgetInteractionSource = WidgetInteractionSource.BROWSE,
                                onWidgetInteraction = onWidgetInteraction,
                                showDragShadow = showDragShadow,
                                bottomContentSpacing = contentBottomEdgeSpacing,
                            )
                        }
                    }

"""),
("""            .collectLatest { onSelectedSubSectionChange(it.toSubSection()) }""",
"""            .collectLatest {
                if (it != minimPage) onSelectedSubSectionChange(it.toSubSection())
            }"""),
("""    personalUserProfile: WidgetUserProfile,
    workUserProfile: WidgetUserProfile?,
) {
    val scope = rememberCoroutineScope()
""",
"""    personalUserProfile: WidgetUserProfile,
    workUserProfile: WidgetUserProfile?,
    minimPage: Int,
) {
    val scope = rememberCoroutineScope()
"""),
("""                    modifier = Modifier.widgetPickerTestTag(WORK_WIDGETS_TAB_TEST_TAG),
                )
            }
        }
    }
""",
"""                    modifier = Modifier.widgetPickerTestTag(WORK_WIDGETS_TAB_TEST_TAG),
                )
            }
        }

        // MiniM OS
        add {
            LeadingIconToolbarTab(
                label = "MiniM",
                contentDescription = "MiniM",
                leadingIcon = Icons.Filled.Home,
                selected = pagerState.currentPage == minimPage,
                onClick = { scope.launch { pagerState.animateScrollToPage(minimPage) } },
            )
        }
    }
"""),
]
for old, new in pairs:
    if s.count(old) != 1:
        sys.exit('!! anchor not found (%d):\n%s' % (s.count(old), old))
    s = s.replace(old, new)
s += '''
// MiniM OS: packages whose widgets appear in the "MiniM" tab.
private val MINIM_WIDGET_PACKAGES = setOf("jp.minim.weather")
'''
open(p, 'w').write(s)
print('  patched ' + p)
