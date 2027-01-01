package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.signOut
import com.example.data.AppRoute
import com.example.data.UiState
import com.example.ui.components.BrandMark
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors
import com.example.viewmodel.EduMindViewModel
import kotlinx.coroutines.launch

private data class NavEntry(val route: AppRoute, val label: String, val icon: ImageVector)

@Composable
fun AuthenticatedAppShell(
    viewModel: EduMindViewModel,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    onAiLanguageLocalChange: (String) -> Unit,
    onSignedOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val notes = (notesState as? UiState.Success)?.data.orEmpty()

    val convsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val convs = (convsState as? UiState.Success)?.data.orEmpty()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val tutorStream by viewModel.tutorStream.collectAsStateWithLifecycle()

    val docsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val docs = (docsState as? UiState.Success)?.data.orEmpty()
    val pdfAiStream by viewModel.pdfAiStream.collectAsStateWithLifecycle()

    val approvedPapersState by viewModel.approvedPapersState.collectAsStateWithLifecycle()
    val myPapersState by viewModel.myPapersState.collectAsStateWithLifecycle()
    val paperSolveStream by viewModel.paperSolveStream.collectAsStateWithLifecycle()

    val quizzesState by viewModel.quizzesState.collectAsStateWithLifecycle()
    val quizzes = (quizzesState as? UiState.Success)?.data.orEmpty()
    val quizGenState by viewModel.quizGenState.collectAsStateWithLifecycle()

    val cardsState by viewModel.flashcardsState.collectAsStateWithLifecycle()
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()
    val isGenCards by viewModel.isGeneratingFlashcards.collectAsStateWithLifecycle()

    val roadmapsState by viewModel.roadmapsState.collectAsStateWithLifecycle()
    val roadmaps = (roadmapsState as? UiState.Success)?.data.orEmpty()
    val isGenRoadmap by viewModel.isGeneratingRoadmap.collectAsStateWithLifecycle()

    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()
    val examPlanStream by viewModel.examPlanStream.collectAsStateWithLifecycle()
    val writingStream by viewModel.writingStream.collectAsStateWithLifecycle()

    val ticketsState by viewModel.ticketsState.collectAsStateWithLifecycle()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()

    val noteGenStream by viewModel.noteGenStream.collectAsStateWithLifecycle()

    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminPapersState by viewModel.adminPapersState.collectAsStateWithLifecycle()
    val adminAnnState by viewModel.adminAnnouncementsState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Sync profile app language if loaded and differs
    LaunchedEffect(profile?.appLanguage) {
        val profLang = profile?.appLanguage
        if (profLang == "EN" || profLang == "UR") {
            if (profLang != appLanguage) onLanguageChange(profLang)
        }
    }

    // Show onboarding if profile exists and onboarding is not completed
    if (profile != null && !profile.onboardingCompleted) {
        OnboardingScreen(
            profile = profile,
            appLanguage = appLanguage,
            onLanguageChange = { lang ->
                onLanguageChange(lang)
                viewModel.updateLanguagePreference(lang)
            },
            onComplete = { name, lvl, inst, deg, dept, sem, lang, aiLang, goals ->
                onLanguageChange(lang)
                onAiLanguageLocalChange(aiLang)
                viewModel.saveProfile(name, lvl, inst, deg, dept, sem, lang, aiLang, goals, true)
            }
        )
        return
    }

    var currentRoute by remember { mutableStateOf(AppRoute.DASHBOARD) }
    BackHandler(enabled = currentRoute != AppRoute.DASHBOARD) {
        currentRoute = AppRoute.DASHBOARD
    }

    val navEntries = remember(strings, isAdmin) {
        buildList {
            add(NavEntry(AppRoute.DASHBOARD, strings.navDashboard, Icons.Default.Dashboard))
            add(NavEntry(AppRoute.TUTOR, strings.navTutor, Icons.Default.AutoAwesome))
            add(NavEntry(AppRoute.NOTES, strings.navNotes, Icons.Default.Description))
            add(NavEntry(AppRoute.PDF_LIBRARY, strings.navLibrary, Icons.Default.PictureAsPdf))
            add(NavEntry(AppRoute.PAST_PAPERS, strings.navPastPapers, Icons.Default.MenuBook))
            add(NavEntry(AppRoute.QUIZ, strings.navQuiz, Icons.Default.Quiz))
            add(NavEntry(AppRoute.FLASHCARDS, strings.navFlashcards, Icons.Default.Style))
            add(NavEntry(AppRoute.STUDY_HUB, strings.navRoadmapPrep, Icons.Default.Route))
            add(NavEntry(AppRoute.PROFILE, strings.navProfile, Icons.Default.Person))
            if (isAdmin) add(NavEntry(AppRoute.ADMIN, strings.navAdmin, Icons.Default.AdminPanelSettings))
        }
    }

    val bottomRoutes = remember(strings) {
        listOf(
            NavEntry(AppRoute.DASHBOARD, strings.navDashboard, Icons.Default.Dashboard),
            NavEntry(AppRoute.TUTOR, strings.navTutor, Icons.Default.AutoAwesome),
            NavEntry(AppRoute.NOTES, strings.navNotes, Icons.Default.Description),
            NavEntry(AppRoute.PDF_LIBRARY, strings.navLibrary, Icons.Default.PictureAsPdf),
            NavEntry(AppRoute.PROFILE, strings.navProfile, Icons.Default.Person)
        )
    }

    val handleLangToggle: (String) -> Unit = { lang ->
        onLanguageChange(lang)
        viewModel.updateLanguagePreference(lang)
    }

    val handleSignOut: () -> Unit = {
        signOut(credentialManager, scope, onSignedOut)
    }

    val contentBody: @Composable () -> Unit = {
        when (currentRoute) {
            AppRoute.DASHBOARD -> DashboardScreen(
                profile = profile,
                notes = notes,
                quizzes = quizzes,
                exams = exams,
                announcements = announcements,
                onNavigate = { currentRoute = it }
            )
            AppRoute.TUTOR -> AiTutorScreen(
                conversations = convs,
                activeConversationId = activeConvId,
                messages = activeMessages,
                streamState = tutorStream,
                defaultAiLanguage = profile?.aiLanguage ?: "MATCH",
                onSelectConversation = viewModel::selectConversation,
                onDeleteConversation = viewModel::deleteConversation,
                onSendMessage = { q, lvl, lang -> viewModel.sendTutorMessage(q, lvl, lang) },
                onSaveMessageToNote = { title, content, lang ->
                    viewModel.createPersonalNote(title, content, "AI Tutor", "Revision Notes", lang)
                },
                onCopyToast = { scope.launch { snackbarHostState.showSnackbar(strings.copied) } }
            )
            AppRoute.NOTES -> NotesScreen(
                notes = notes,
                appLanguage = appLanguage,
                noteGenStream = noteGenStream,
                onCreateNote = viewModel::createPersonalNote,
                onUpdateNote = viewModel::updateNoteContent,
                onTogglePin = viewModel::togglePinNote,
                onDeleteNote = viewModel::deleteNote,
                onGenerateAiNote = viewModel::generateAndPreviewAiNote,
                onSaveAiNote = viewModel::saveGeneratedNote,
                onClearAiStream = viewModel::clearNoteGenStream,
                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
            AppRoute.PDF_LIBRARY -> PdfLibraryScreen(
                documents = docs,
                aiLanguage = profile?.aiLanguage ?: "MATCH",
                pdfAiStream = pdfAiStream,
                onRegisterPdf = viewModel::registerPdfDocument,
                onAnalyzePage = viewModel::analyzePdfPage,
                onClearAiStream = viewModel::clearPdfAiStream,
                onDeleteDocument = viewModel::deletePdfDocument
            )
            AppRoute.PAST_PAPERS -> PastPapersScreen(
                approvedPapers = (approvedPapersState as? UiState.Success)?.data.orEmpty(),
                myPapers = (myPapersState as? UiState.Success)?.data.orEmpty(),
                appLanguage = appLanguage,
                solveStream = paperSolveStream,
                onSubmitPaper = viewModel::submitPastPaper,
                onSolveWithAi = viewModel::solvePastPaperWithAi,
                onClearSolveStream = viewModel::clearPaperSolveStream
            )
            AppRoute.QUIZ -> QuizScreen(
                quizHistory = quizzes,
                quizGenState = quizGenState,
                appLanguage = appLanguage,
                onGenerateQuiz = viewModel::generateQuiz,
                onSaveResult = viewModel::saveQuizAttempt,
                onClearQuiz = viewModel::clearGeneratedQuiz
            )
            AppRoute.FLASHCARDS -> FlashcardsScreen(
                cards = cards,
                appLanguage = appLanguage,
                isGenerating = isGenCards,
                onGenerateCards = viewModel::generateAndSaveFlashcards,
                onToggleLearned = viewModel::toggleFlashcardLearned,
                onDeleteCard = viewModel::deleteFlashcard
            )
            AppRoute.STUDY_HUB -> StudyHubScreen(
                roadmaps = roadmaps,
                exams = exams,
                appLanguage = appLanguage,
                isGeneratingRoadmap = isGenRoadmap,
                examPlanStream = examPlanStream,
                writingStream = writingStream,
                onGenerateRoadmap = viewModel::generateAndSaveRoadmap,
                onToggleMilestone = viewModel::toggleRoadmapMilestone,
                onDeleteRoadmap = viewModel::deleteRoadmap,
                onAddExam = viewModel::addExam,
                onUpdateExamProgress = viewModel::updateExamProgress,
                onGenerateExamPlan = viewModel::generateExamStudyPlan,
                onDeleteExam = viewModel::deleteExam,
                onRunWriting = viewModel::runWritingAssistant,
                onSaveWritingToNote = { t, c, l -> viewModel.createPersonalNote(t, c, "Writing", "Class Notes", l) },
                onCopyToast = { scope.launch { snackbarHostState.showSnackbar(strings.copied) } }
            )
            AppRoute.PROFILE -> ProfileAndSettingsScreen(
                profile = profile,
                tickets = tickets,
                appLanguage = appLanguage,
                onLanguageChange = handleLangToggle,
                onAiLanguageChange = { aiL ->
                    onAiLanguageLocalChange(aiL)
                    viewModel.updateAiLanguagePreference(aiL)
                },
                onSaveProfile = { name, lvl, inst, deg, dept, sem, lang, aiLang, goals ->
                    viewModel.saveProfile(name, lvl, inst, deg, dept, sem, lang, aiLang, goals, true)
                },
                onSubmitTicket = viewModel::submitTicket,
                onDeleteAccount = { viewModel.deleteAccountDoc(onComplete = handleSignOut) },
                onSignOut = handleSignOut
            )
            AppRoute.ADMIN -> AdminDashboardScreen(
                isAdmin = isAdmin,
                users = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                papers = (adminPapersState as? UiState.Success)?.data.orEmpty(),
                announcements = (adminAnnState as? UiState.Success)?.data.orEmpty(),
                onModeratePaper = viewModel::moderatePaper,
                onUpdateUserPlan = viewModel::setUserPlanAdmin,
                onPublishAnnouncement = viewModel::publishAnnouncement,
                onDeleteAnnouncement = viewModel::deleteAnnouncement
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            // Tablet / Desktop permanent #26364B sidebar layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(
                    modifier = Modifier
                        .width(240.dp)
                        .fillMaxHeight()
                        .background(edu.sidebar)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BrandMark(compact = true, onDark = true)
                    Spacer(Modifier.height(10.dp))
                    LanguageSelectorPill(currentLanguage = appLanguage, onToggleLanguage = handleLangToggle, darkSurface = true)
                    Spacer(Modifier.height(12.dp))
                    navEntries.forEach { entry ->
                        SidebarNavItem(
                            entry = entry,
                            selected = currentRoute == entry.route,
                            onClick = { currentRoute = entry.route }
                        )
                    }
                }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier.weight(1f)
                ) { inner ->
                    Box(modifier = Modifier.padding(inner).fillMaxSize()) {
                        contentBody()
                    }
                }
            }
        } else {
            // Phone layout with Drawer + Bottom NavigationBar
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = edu.sidebar) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            BrandMark(compact = true, onDark = true)
                            Spacer(Modifier.height(10.dp))
                            LanguageSelectorPill(currentLanguage = appLanguage, onToggleLanguage = handleLangToggle, darkSurface = true)
                            Spacer(Modifier.height(12.dp))
                            navEntries.forEach { entry ->
                                SidebarNavItem(
                                    entry = entry,
                                    selected = currentRoute == entry.route,
                                    onClick = {
                                        currentRoute = entry.route
                                        scope.launch { drawerState.close() }
                                    }
                                )
                            }
                        }
                    }
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        Surface(color = edu.sidebar, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("drawer_menu_button")
                                    ) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = edu.onSidebar)
                                    }
                                    BrandMark(compact = true, onDark = true)
                                }
                                LanguageSelectorPill(
                                    currentLanguage = appLanguage,
                                    onToggleLanguage = handleLangToggle,
                                    darkSurface = true
                                )
                            }
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = edu.cardMain) {
                            bottomRoutes.forEach { entry ->
                                NavigationBarItem(
                                    selected = currentRoute == entry.route,
                                    onClick = { currentRoute = entry.route },
                                    icon = { Icon(entry.icon, contentDescription = entry.label) },
                                    label = { Text(entry.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = edu.cardSecondary
                                    ),
                                    modifier = Modifier.testTag("bottom_nav_${entry.route.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { inner ->
                    Box(modifier = Modifier.padding(inner).fillMaxSize()) {
                        contentBody()
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    entry: NavEntry,
    selected: Boolean,
    onClick: () -> Unit
) {
    val edu = LocalEduColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) edu.sidebarActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag("nav_${entry.route.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            entry.icon,
            contentDescription = entry.label,
            tint = if (selected) edu.onSidebar else edu.onSidebarMuted,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) edu.onSidebar else edu.onSidebarMuted,
            maxLines = 1
        )
    }
}
