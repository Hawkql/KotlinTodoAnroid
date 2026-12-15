package ru.stefan.todolist.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.stefan.todolist.ui.colorpicker.ColorPickerScreen
import ru.stefan.todolist.ui.edit.EditTodoRoute
import ru.stefan.todolist.ui.edit.EditTodoViewModel
import ru.stefan.todolist.ui.list.TodoListScreen
import ru.stefan.todolist.ui.list.TodoListViewModel

private const val SCREEN_ANIM_MS = 300
private const val PICKER_ANIM_MS = 400

@Composable
fun TodoNavHost(
    listViewModel: TodoListViewModel,
    editViewModelFactory: ViewModelProvider.Factory,
    navController: NavHostController = rememberNavController(),
) {
    val drafts = rememberSaveable(saver = EditDrafts.Saver) { EditDrafts() }

    NavHost(
        navController = navController,
        startDestination = Routes.LIST,
        enterTransition = { slideIntoContainer(SlideDirection.Start, tween(SCREEN_ANIM_MS)) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start, tween(SCREEN_ANIM_MS)) },
        popEnterTransition = { slideIntoContainer(SlideDirection.End, tween(SCREEN_ANIM_MS)) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, tween(SCREEN_ANIM_MS)) },
    ) {
        composable(Routes.LIST) { entry ->
            val state by listViewModel.state.collectAsStateWithLifecycle()
            TodoListScreen(
                state = state,
                onAction = listViewModel::dispatch,
                onItemClick = { id ->
                    if (entry.isResumed) navController.navigate(Routes.edit(id)) { launchSingleTop = true }
                },
                onAddClick = {
                    if (entry.isResumed) navController.navigate(Routes.edit()) { launchSingleTop = true }
                },
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(
                navArgument(Routes.ARG_TODO_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
            exitTransition = {
                if (targetState.isColorPicker) editorUnderPickerExit()
                else slideOutOfContainer(SlideDirection.Start, tween(SCREEN_ANIM_MS))
            },
            popEnterTransition = {
                if (initialState.isColorPicker) editorUnderPickerEnter()
                else slideIntoContainer(SlideDirection.End, tween(SCREEN_ANIM_MS))
            },
        ) { entry ->
            val todoId = entry.arguments?.getString(Routes.ARG_TODO_ID)
            val editViewModel: EditTodoViewModel = viewModel(factory = editViewModelFactory)
            val editState by editViewModel.state.collectAsStateWithLifecycle()
            val pickedColor by entry.savedStateHandle
                .getStateFlow<Int?>(Routes.RESULT_PICKED_COLOR, null)
                .collectAsState()

            LaunchedEffect(editState.isSaved) {
                if (editState.isSaved) {
                    drafts.remove(todoId)
                    navController.popBackStack()
                }
            }

            val loaded = editState.initial
            if (loaded != null) EditTodoRoute(
                initialState = remember(todoId) { drafts[todoId] ?: loaded },
                onDraftChange = { drafts.put(todoId, it) },
                pickedColorArgb = pickedColor,
                onPickedColorConsumed = { entry.savedStateHandle[Routes.RESULT_PICKED_COLOR] = null },
                onOpenColorPicker = { color ->
                    if (entry.isResumed) {
                        navController.navigate(Routes.colorPicker(color.toArgb())) { launchSingleTop = true }
                    }
                },
                onSave = { item -> if (entry.isResumed) editViewModel.save(item) },
                onBack = { if (entry.isResumed) navController.popBackStack() },
            )
        }

        composable(
            route = Routes.COLOR_PICKER,
            arguments = listOf(
                navArgument(Routes.ARG_COLOR) {
                    type = NavType.IntType
                    defaultValue = Color.White.toArgb()
                },
            ),
            enterTransition = { colorPickerEnter() },
            popExitTransition = { colorPickerExit() },
        ) { entry ->
            val initialColor = Color(entry.arguments?.getInt(Routes.ARG_COLOR) ?: Color.White.toArgb())
            ColorPickerScreen(
                initialColor = initialColor,
                onDone = { color ->
                    if (entry.isResumed) {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(Routes.RESULT_PICKED_COLOR, color.toArgb())
                        navController.popBackStack()
                    }
                },
                onCancel = { if (entry.isResumed) navController.popBackStack() },
            )
        }
    }
}

private val NavBackStackEntry.isResumed: Boolean
    get() = lifecycle.currentState == Lifecycle.State.RESUMED

private val NavBackStackEntry.isColorPicker: Boolean
    get() = destination.route == Routes.COLOR_PICKER

private val PickerOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 1f)

private fun colorPickerEnter(): EnterTransition =
    slideInVertically(tween(PICKER_ANIM_MS, easing = FastOutSlowInEasing)) { fullHeight -> fullHeight / 2 } +
        scaleIn(tween(PICKER_ANIM_MS, easing = FastOutSlowInEasing), initialScale = 0.6f, transformOrigin = PickerOrigin) +
        fadeIn(tween(PICKER_ANIM_MS / 2))

private fun colorPickerExit(): ExitTransition =
    slideOutVertically(tween(PICKER_ANIM_MS, easing = FastOutSlowInEasing)) { fullHeight -> fullHeight / 2 } +
        scaleOut(tween(PICKER_ANIM_MS, easing = FastOutSlowInEasing), targetScale = 0.6f, transformOrigin = PickerOrigin) +
        fadeOut(tween(PICKER_ANIM_MS / 2, delayMillis = PICKER_ANIM_MS / 2))

private fun editorUnderPickerExit(): ExitTransition =
    scaleOut(tween(PICKER_ANIM_MS), targetScale = 0.92f) + fadeOut(tween(PICKER_ANIM_MS), targetAlpha = 0.3f)

private fun editorUnderPickerEnter(): EnterTransition =
    scaleIn(tween(PICKER_ANIM_MS), initialScale = 0.92f) + fadeIn(tween(PICKER_ANIM_MS), initialAlpha = 0.3f)
