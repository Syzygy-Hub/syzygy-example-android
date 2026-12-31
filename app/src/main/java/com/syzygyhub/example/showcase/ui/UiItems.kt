package com.syzygyhub.example.showcase.ui

import com.syzygyhub.example.showcase.ShowcaseItem

/** What 3.5.7 added, then a gallery of every public component, in the order shown. */
internal val uiItems: List<ShowcaseItem> =
    listOf(
        ShowcaseItem(
            "Screen state",
            "LoadStateView: loading, empty, failed and loaded, from one LoadState. SyzygyStateStrings holds its words.",
        ) { ScreenStateContent() },
        ShowcaseItem(
            "Error view",
            "ErrorStateView: an error's message, with retry only if trying again may help.",
        ) { ErrorContent() },
        ShowcaseItem(
            "Forms",
            "FormField and validationMessages: messages from the app's own rules, after a change or on submit.",
        ) { FormContent() },
        ShowcaseItem(
            "Dates",
            "SyzygyDateFormatter, DatePickerField and FormattedDateText, in a locale you choose.",
        ) { DateContent() },
        ShowcaseItem(
            "Images",
            "LazyImageView: pictures from a server inside the app. Failures are reported.",
        ) { ImageContent() },
        ShowcaseItem(
            "Phone numbers",
            "PhoneInput, PhoneCountry, formatPhoneNumber and sanitizePhoneNumber: grouped as each country writes them.",
        ) { PhoneContent() },
        ShowcaseItem(
            "Paged list",
            "PagedList: asks for the next page when the last row shows.",
        ) { FeedContent() },
        ShowcaseItem(
            "Offline banner",
            "NetworkStatusBanner and NetworkBannerAlignment: follows a detector. This one is a fake you switch.",
        ) { BannerContent() },
        ShowcaseItem(
            "Logging and tracking",
            "A tap is logged and tracked only by a button with a tracking name.",
        ) { TrackingContent() },
        ShowcaseItem(
            "Buttons",
            "PrimaryButton, SecondaryButton, GhostButton, DestructiveButton, IconButton and AppFloatingActionButton.",
        ) { ButtonsContent() },
        ShowcaseItem(
            "Inputs",
            "Every input of the library, with its value: choices, text, numbers, codes and dates.",
        ) { InputsContent() },
        ShowcaseItem(
            "Feedback",
            "ToastView, AppSnackbar, InlineAlert, ProgressBar, CircularProgress, LoadingView, SkeletonView, " +
                "EmptyStateView and PullToRefresh.",
        ) { FeedbackContent() },
        ShowcaseItem(
            "Display",
            "Cards, rows, avatars, badges, chips, ratings, statistics, accordions and timelines.",
        ) { DisplayContent() },
        ShowcaseItem(
            "Navigation",
            "AppBar, BackButton, TabBar, FloatingTabBar, Breadcrumbs, StepIndicator, PagerView, PageControl, " +
                "SideMenu and NavigationTransitions.",
        ) { NavigationContent() },
        ShowcaseItem(
            "Overlays",
            "ModalDialog, ConfirmDialog, BottomSheet, ActionSheet, Popover and Tooltip.",
        ) { OverlaysContent() },
        ShowcaseItem(
            "Layout",
            "FlowLayout, AdaptiveStack, StickyHeader, LabeledDivider, KeyboardAvoidingScrollView and SafeAreaWrapper.",
        ) { LayoutContent() },
        ShowcaseItem(
            "Theme and tokens",
            "SyzygyTheme and its parts in light, dark, high contrast and a custom theme. Only the panel changes.",
        ) { ThemeContent() },
    )
