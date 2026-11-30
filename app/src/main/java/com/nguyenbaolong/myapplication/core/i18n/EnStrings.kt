package com.nguyenbaolong.myapplication.core.i18n

val EnStrings = AppStrings(
    // Bottom Nav
    navToday = "Today",
    navPlanner = "Planner",
    navJournal = "Journal",
    navStats = "Stats",
    navSettings = "Settings",

    // Common
    save = "Save",
    cancel = "Cancel",
    close = "Close",
    edit = "Edit",
    delete = "Delete",
    add = "Add",
    done = "Done",
    gotIt = "Got it",
    skip = "Skip",
    next = "Next",
    back = "Back",
    getStarted = "Get Started",
    retry = "Retry",

    // Time of Day
    morning = "Morning",
    afternoon = "Afternoon",
    evening = "Evening",
    anyTime = "Any Time",
    other = "Other",

    // Today
    quickMove = "Quick Move",
    focus = "Focus",
    aiPlan = "AI Plan",
    journal = "Journal",
    todayTitle = "Today",
    allDoneToday = "All done today",
    oneGoalLeft = "1 goal left",
    goalsLeftFormat = { count -> "$count goals left" },
    tasksTab = "Tasks",
    habitsTab = "Habits",
    noTasksYetTapPlus = "No tasks yet — tap +",
    allTasksDone = "All tasks done!",
    noHabitsYetTapPlus = "No habits yet — tap +",
    allHabitsDone = "All habits done!",
    rescuePrompt = "Just 1 quick win today?",
    rescueMoveCta = "Move",
    primaryGoalLabel = "Primary Goal",
    companionNameLabel = "Companion Name",
    editGoalAndName = "Edit Goal & Name",
    scenicHabitatLabel = "SCENIC HABITAT",
    levelUpPrefix = "Level Up!",
    cheerMessages = listOf("You got this!", "Nice step!", "Keep going!", "Proud of you!", "Small wins count!"),
    shieldTitleFormat = { cur, max -> "Streak Shields ($cur/$max)" },
    shieldDescriptionFormat = { xp, max -> "Earn +1 Shield every $xp XP (max $max) to protect streaks on rest days." },

    // Coins
    coinTaskDone = "Task done",
    coinHabitDone = "Habit done",
    coinQuickMove = "Quick Move",
    coinFocusSprint = "Focus Sprint",
    coinBreathingDone = "Breathing done",
    coinJournalSaved = "Journal saved",
    coinAllDone = "All done!",

    // Shop & Bag
    shopTitle = "Shop",
    bagTitleFormat = { name -> "$name's Bag" },
    catOutfits = "Outfits",
    catProps = "Props",
    catColors = "Colors",
    catHabitats = "Habitats",
    owned = "Owned",
    equipped = "Equipped",
    equipNow = "Equip Now",
    buyLabel = "Buy",
    needMoreFormat = { missing -> "Need $missing more" },
    visitShop = "Visit Shop",

    // Planner, Tasks & Habits
    plannerTitle = "Planner",
    dailySchedule = "Daily Schedule",
    coreHabits = "Core Habits",
    newTask = "New Task",
    editTask = "Edit Task",
    taskHint = "What do you want to finish?",
    addFirstTask = "Add First Task",
    createFirstHabit = "Create First Habit",
    thisWeek = "This week",
    activeHabitsFormat = { count -> "ACTIVE HABITS • $count" },
    dayStreakSuffix = "day",
    aiPlannerTitle = "AI Smart Plan",
    addSelectedFormat = { count -> "Add Selected ($count)" },

    // Quick Move
    quickMoveHeader = "Quick Move",
    spin = "Spin",
    spinAgain = "Spin Again",
    startMove = "Start Move",
    pause = "Pause",
    resume = "Resume",
    skipExercise = "Finish",
    logToJournalFitness = "Log to Journal (Fitness)",
    loggedToJournal = "Saved to Journal",

    // Focus & Breathing
    focusSprintMode = "Focus Sprint",
    boxBreathingMode = "Box Breathing",
    startFocus = "Start Focus",
    stop = "Stop",
    reviewAndSave = "Review & Save",
    breatheIn = "Breathe In",
    breatheHold = "Hold",
    breatheOut = "Breathe Out",

    // Journal & Voice
    journalInputHint = "What did you accomplish?",
    voicePrompt = "Speak effort (e.g. 'Studied English for 30 minutes this morning')",
    voiceListening = "Listening...",
    quickExamplesLabel = "Tap an example:",
    quickExamples = listOf(
        "Studied English 30 mins this morning",
        "Ran 25 mins this afternoon",
        "Deep coding 1 hour tonight"
    ),
    energyPulseLabel = "Energy Pulse",
    energyHigh = "High",
    energySteady = "Steady",
    energyLow = "Low",
    daysAgoFormat = { d -> "$d days ago" },
    confirmEffort = "Confirm Effort",
    saveLog = "Save Entry",
    reRecord = "Re-record",

    // Stats & Receipt
    statsTitle = "Stats",
    filterToday = "Today",
    filterWeek = "Week",
    filterAll = "All Time",
    taskCompletion = "Tasks",
    habitConsistency = "Habits",
    personalInsights = "Insights",
    activityHeatmap = "Activity Heatmap",
    shareCard = "Share Card",
    dailyReceipt = "Daily Receipt",
    saveToGallery = "Save Image",
    shareNow = "Share",

    // Settings
    settingsHeader = "SETTINGS",
    settingsTitle = "Settings",
    sectionPreferences = "PREFERENCES",
    sectionAboutPrivacy = "PRIVACY",
    sectionReminders = "REMINDERS",
    sectionData = "DATA & BACKUP",
    languageTitle = "Language",
    languageSubtitle = "Switch app & voice language instantly",
    langVietnamese = "Tiếng Việt",
    langEnglish = "English",
    langSystem = "System",
    startOfDayTitle = "Start of Day",
    startOfDaySubtitle = "Reset boundary for streaks",
    displayThemeTitle = "Theme",
    displayThemeSubtitle = "Light or Dark appearance",
    themeLight = "Light",
    themeDark = "Dark",
    themeSystem = "System",
    speechLanguageTitle = "Voice Engine",
    speechLanguageSubtitle = "English (en-US) • On-device",
    reduceAnimationsTitle = "Reduce Motion",
    reduceAnimationsSubtitle = "Calmer transitions & less motion",
    soundEffectsTitle = "Sound Effects",
    soundEffectsSubtitle = "Soft acoustic chimes (auto-mutes in Silent mode)",
    soundLevelSoft = "Soft",
    soundLevelBalanced = "Balanced",
    soundLevelCrisp = "Crisp",
    replayGuideTitle = "App Guide",
    replayGuideSubtitle = "Replay quick walkthrough",
    replayAction = "Replay",
    privacyBadge = "100% Offline • Zero Cloud",
    exportJson = "Export JSON",
    exportCsv = "Export CSV",
    wipeAllData = "Erase All Data",

    // Onboarding
    stepOfFormat = { cur, total -> "$cur / $total" },
    onboardingBadges = listOf("Today & Mascot", "Coins & Outfits", "Quick Move & Focus", "Offline Journal"),
    onboardingTitles = listOf(
        "Your Cozy Daily World",
        "Earn Coins, Dress Effy",
        "Move & Focus Anytime",
        "100% Offline Journal"
    ),
    onboardingSubtitles = listOf(
        "Track tasks and habits in one calm ring alongside your living companion.",
        "Every completed goal earns coins to unlock hats, outfits, and scenic habitats.",
        "Spin 60-second desk exercises, run Focus Sprints, or reset with Box Breathing.",
        "Log by voice or text with zero cloud tracking and share Daily Effort Receipts."
    ),

    // AI Assistant & Coach
    aiCoachTitle = "AI Coach",
    aiCoachEmptyTitle = "Chat with Effy AI",
    aiCoachEmptySubtitle = "Ask for focus advice, habit ideas, or gentle accountability.",
    aiCoachInputHint = "Ask AI Coach...",
    aiCoachQuickPrompts = listOf(
        "Help me plan a focused 30-min block today",
        "Suggest a realistic morning habit",
        "How do I restart after missing a day?"
    ),
    aiShareTodayContext = "Share today's tasks & habits",
    aiClearChat = "Clear",
    aiSend = "Send",
    aiStop = "Stop",
    aiServerOnline = "Online",
    aiServerOffline = "Offline",
    aiServerDisabled = "Turned Off",
    aiChecking = "Connecting...",
    aiSourceServer = "Smart AI",
    aiSourceOffline = "Offline Plan",
    aiGenerating = "Thinking...",
    aiGenerate = "Generate",
    aiPromptPlaceholder = "What goal do you want to plan? (e.g. 5K running, daily coding)",
    aiFallbackNotice = "AI temporarily unavailable — showing offline plan",
    aiStopAndOffline = "Stop • Use Fast Offline",
    aiProposalPlanLabel = "PROPOSAL PLAN",
    aiSelectedCountFormat = { selected, total -> "$selected of $total selected" },
    aiQuickIdeas = listOf(
        "5K Running" to "Run 5km marathon",
        "Study Kotlin" to "Study Kotlin and build apps",
        "Better Sleep" to "Improve sleep and reduce stress",
        "Deep Work" to "Deep work sprint for project"
    ),
    aiItemTypeTask = "Task",
    aiItemTypeHabit = "Habit",
    aiDailyLabel = "Daily",
    aiDayShortLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    aiAddedToastFormat = { tasks, habits ->
        buildString {
            append("Added ")
            if (tasks > 0) append("$tasks task${if (tasks > 1) "s" else ""}")
            if (tasks > 0 && habits > 0) append(" & ")
            if (habits > 0) append("$habits habit${if (habits > 1) "s" else ""}")
            append(" to your Planner")
        }
    },
    aiTurnIntoPlan = "Turn into Plan",
    aiCoachPlanTitle = "AI Coach Plan",
    aiServerUrlTitle = "Local AI Server URL",
    aiServerUrlSubtitle = "Use PC LAN IP on physical phones",
    aiServerUrlHint = "http://192.168.1.x:8000",
    aiTestConnection = "Test Connection",
    aiResetDefaultUrl = "Reset Default",
    aiConnectionOk = "Connected",
    sectionAiAssistant = "AI ASSISTANT",
    aiEnableTitle = "Enable AI Assistant",
    aiEnableSubtitle = "Use AI Coach chat and smart routine suggestions",
    aiShareContextTitle = "Share Today Tasks & Habits",
    aiShareContextSubtitle = "Off by default. Never sends private Journal text.",
    aiErrDisabled = "AI Assistant is turned off in Settings.",
    aiErrInvalidUrl = "AI service configuration is invalid.",
    aiErrUnauthorized = "Session expired. Please retry.",
    aiErrPersonaNotFound = "AI profile is currently unavailable.",
    aiErrRateLimitedFormat = { sec ->
        if (sec != null) "Too many messages. Please wait ${sec}s."
        else "Too many messages. Please wait a moment."
    },
    aiErrServerBusyFormat = { sec ->
        if (sec != null) "AI Assistant is busy. Retry in ${sec}s."
        else "AI Assistant is busy. Please try again shortly."
    },
    aiErrGenerationFailed = "Could not generate a reply. Please try again.",
    aiErrTimeout = "Response timed out. Please try again.",
    aiErrNetwork = "Cannot connect to AI Assistant right now. Check your network."
)
