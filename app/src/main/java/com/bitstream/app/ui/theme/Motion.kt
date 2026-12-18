package com.bitstream.app.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * The app's motion, in one place.
 *
 * Every surface that appears, moves or resizes takes its timing from here, so
 * nothing runs on a private clock: a sheet and the scrim under it settle
 * together, a page and the pill that selected it finish together, and a
 * dismissal is shorter than the entrance because the user has already decided.
 *
 * Page changes use eased tweens rather than springs so the incoming and outgoing
 * halves of a transition always finish on the same frame. Springs stay on the
 * things that should feel physical: the navigation pill, press feedback and the
 * dialog surfaces.
 */
object Motion {
    /** A small state change inside a surface: a colour, a tick, a label. */
    const val Fast = 120

    /** The standard transition: a selection, a row, a fade. */
    const val Standard = 220

    /** A larger surface moving further, such as a full-screen page or sheet. */
    const val Emphasized = 300

    /** Dismissals: quicker than the entrance, because the choice is made. */
    const val Exit = 180

    /** How far an incoming page travels, as a fraction of its width. */
    const val PageTravel = 2

    /** How far the page being covered travels, slightly less than the newcomer. */
    const val PageCoverTravel = 5

    /** How far a full-screen picker travels, as a fraction of its width. */
    const val SheetTravel = 3

    /** How far a wizard step travels. Steps are shorter than full pages. */
    const val StepTravel = 3

    /** Travel: quick, softly damped, no visible bounce. */
    fun <T> travel(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMedium
    )

    /** A surface settling into place: the same curve, slightly softer. */
    fun <T> settle(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.9f,
        stiffness = Spring.StiffnessMediumLow
    )

    /** Press feedback: fast enough to feel like the touch itself. */
    fun <T> press(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = 900f
    )

    /** A plain fade, for surfaces that should not move while they appear. */
    fun fade(durationMillis: Int = Standard): FiniteAnimationSpec<Float> =
        tween(durationMillis = durationMillis)

    /**
     * The shared page transition used for a bottom-tab change and for a pushed
     * route: the incoming page slides from the side it belongs to while easing up
     * from a hair smaller, and the outgoing page leaves the other way while
     * dimming. The scale gives the pair depth instead of making them read as one
     * flat strip of the same picture sliding past.
     */
    fun pageEnter(forward: Boolean = true): EnterTransition =
        fadeIn(tween(Standard, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(Emphasized, easing = FastOutSlowInEasing)) { width ->
                if (forward) width / PageTravel else -width / PageTravel
            } +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(Emphasized, easing = FastOutSlowInEasing)
            )

    fun pageExit(forward: Boolean = true): ExitTransition =
        fadeOut(tween(Exit, easing = FastOutLinearInEasing)) +
            slideOutHorizontally(tween(Emphasized, easing = FastOutLinearInEasing)) { width ->
                if (forward) -width / PageCoverTravel else width / PageCoverTravel
            } +
            scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(Emphasized, easing = FastOutLinearInEasing)
            )

    /**
     * Tab roots swap through a short fade-through instead of sliding a full
     * page over another one. Home and Search are the heaviest screens in the
     * app (hero pager, poster rows, grids of images), and sliding/scaling both
     * of them at once was the one page change that visibly dropped frames.
     * Fading the old tab out first and the new one in keeps only one heavy
     * page on screen for most of the swap.
     */
    fun tabEnter(forward: Boolean = true): EnterTransition =
        fadeIn(tween(180, delayMillis = 80, easing = FastOutSlowInEasing)) +
            slideInHorizontally(
                tween(220, delayMillis = 80, easing = FastOutSlowInEasing)
            ) { width ->
                if (forward) width / 5 else -width / 5
            }

    /**
     * The old tab is deliberately taken out quickly instead of sliding along
     * with the new one. Home and Search are heavy enough that drawing both of
     * them for the whole animation dropped frames; a short hand-off leaves the
     * incoming page as the only heavy thing moving.
     */
    fun tabExit(): ExitTransition =
        fadeOut(tween(80, easing = FastOutLinearInEasing))

    /**
     * A wizard step changes inside the same page, so it travels less than a full
     * route. The direction still follows the step, forward or back.
     */
    fun stepEnter(forward: Boolean = true): EnterTransition =
        fadeIn(tween(Standard, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(Emphasized, easing = FastOutSlowInEasing)) { width ->
                if (forward) width / StepTravel else -width / StepTravel
            } +
            scaleIn(
                initialScale = 0.97f,
                animationSpec = tween(Emphasized, easing = FastOutSlowInEasing)
            )

    fun stepExit(forward: Boolean = true): ExitTransition =
        fadeOut(tween(Exit, easing = FastOutLinearInEasing)) +
            slideOutHorizontally(tween(Emphasized, easing = FastOutLinearInEasing)) { width ->
                if (forward) -width / (StepTravel * 2) else width / (StepTravel * 2)
            } +
            scaleOut(
                targetScale = 0.99f,
                animationSpec = tween(Emphasized, easing = FastOutLinearInEasing)
            )

    /**
     * A player or picker sheet enters from the right and leaves back to the right,
     * so it reads as a panel that was pulled over the video rather than a page
     * that keeps travelling through it.
     */
    fun sheetEnter(): EnterTransition =
        fadeIn(tween(Standard, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(Emphasized, easing = FastOutSlowInEasing)) { width ->
                width / SheetTravel
            } +
            scaleIn(
                initialScale = 0.97f,
                animationSpec = tween(Emphasized, easing = FastOutSlowInEasing)
            )

    fun sheetExit(): ExitTransition =
        fadeOut(tween(Exit, easing = FastOutLinearInEasing)) +
            slideOutHorizontally(tween(Emphasized, easing = FastOutLinearInEasing)) { width ->
                width / SheetTravel
            } +
            scaleOut(
                targetScale = 0.98f,
                animationSpec = tween(Emphasized, easing = FastOutLinearInEasing)
            )

    /** A popup or a centered card: a small pop, no travel. */
    fun popupEnter(): EnterTransition =
        fadeIn(fade(Standard)) + scaleIn(initialScale = 0.94f, animationSpec = settle())

    fun popupExit(): ExitTransition =
        fadeOut(fade(Exit)) + scaleOut(targetScale = 0.96f, animationSpec = settle())
}