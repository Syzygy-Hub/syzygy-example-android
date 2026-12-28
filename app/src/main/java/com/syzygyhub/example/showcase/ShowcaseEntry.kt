package com.syzygyhub.example.showcase

/** One public feature: what it is, and the controls that exercise it. */
class ShowcaseEntry(
    val title: String,
    val summary: String,
    val actions: List<ShowcaseAction>,
    val toggle: ShowcaseToggle? = null,
)

/** A switch. [onChange] returns the text to show as the result. */
class ShowcaseToggle(
    val label: String,
    val isOn: () -> Boolean,
    val onChange: (Boolean) -> String,
)

/** A button. [run] returns the text to show as the result. */
class ShowcaseAction(
    val label: String,
    val run: suspend () -> String,
)

internal fun entry(
    title: String,
    summary: String,
    vararg actions: ShowcaseAction,
) = ShowcaseEntry(title, summary, actions.toList())

internal fun action(
    label: String,
    run: suspend () -> String,
) = ShowcaseAction(label, run)
