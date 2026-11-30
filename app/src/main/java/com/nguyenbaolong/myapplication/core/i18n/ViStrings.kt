package com.nguyenbaolong.myapplication.core.i18n

val ViStrings = AppStrings(
    // Bottom Nav (Strict 1-line labels on 360dp screens)
    navToday = "Hôm nay",
    navPlanner = "Kế hoạch",
    navJournal = "Nhật ký",
    navStats = "Thống kê",
    navSettings = "Cài đặt",

    // Common
    save = "Lưu",
    cancel = "Hủy",
    close = "Đóng",
    edit = "Sửa",
    delete = "Xóa",
    add = "Thêm",
    done = "Xong",
    gotIt = "Đã hiểu",
    skip = "Bỏ qua",
    next = "Tiếp",
    back = "Quay lại",
    getStarted = "Bắt đầu",
    retry = "Thử lại",

    // Time of Day
    morning = "Sáng",
    afternoon = "Chiều",
    evening = "Tối",
    anyTime = "Bất kỳ lúc nào",
    other = "Khác",

    // Today
    quickMove = "Vận động",
    focus = "Tập trung",
    aiPlan = "Gợi ý AI",
    journal = "Nhật ký",
    todayTitle = "Hôm nay",
    allDoneToday = "Hoàn thành hết hôm nay",
    oneGoalLeft = "Còn 1 mục tiêu",
    goalsLeftFormat = { count -> "Còn $count mục tiêu" },
    tasksTab = "Việc làm",
    habitsTab = "Thói quen",
    noTasksYetTapPlus = "Chưa có việc — bấm +",
    allTasksDone = "Xong hết việc hôm nay!",
    noHabitsYetTapPlus = "Chưa có thói quen — bấm +",
    allHabitsDone = "Xong hết thói quen!",
    rescuePrompt = "Làm nhanh 1 bài tập nhỏ nhé?",
    rescueMoveCta = "Tập ngay",
    primaryGoalLabel = "Mục tiêu chính",
    companionNameLabel = "Tên linh vật",
    editGoalAndName = "Sửa mục tiêu & tên",
    scenicHabitatLabel = "PHÔNG NỀN CẢNH QUAN",
    levelUpPrefix = "Lên cấp!",
    cheerMessages = listOf("Cố lên nhé!", "Tuyệt vời!", "Làm tốt lắm!", "Tự hào về bạn!", "Từng bước nhỏ!"),
    shieldTitleFormat = { cur, max -> "Khiên Chuỗi ($cur/$max)" },
    shieldDescriptionFormat = { xp, max -> "Tích đủ mỗi $xp XP nhận +1 Khiên (tối đa $max) để bảo vệ chuỗi ngày nghỉ." },

    // Coins
    coinTaskDone = "Xong việc",
    coinHabitDone = "Xong thói quen",
    coinQuickMove = "Vận động nhanh",
    coinFocusSprint = "Phiên tập trung",
    coinBreathingDone = "Thở thư giãn",
    coinJournalSaved = "Đã ghi nhật ký",
    coinAllDone = "Trọn vẹn ngày!",

    // Shop & Bag
    shopTitle = "Cửa hàng",
    bagTitleFormat = { name -> "Túi của $name" },
    catOutfits = "Trang phục",
    catProps = "Phụ kiện",
    catColors = "Màu lông",
    catHabitats = "Phông nền",
    owned = "Đã có",
    equipped = "Đang dùng",
    equipNow = "Trang bị ngay",
    buyLabel = "Mua",
    needMoreFormat = { missing -> "Thiếu $missing xu" },
    visitShop = "Mở Cửa hàng",

    // Planner, Tasks & Habits
    plannerTitle = "Kế hoạch",
    dailySchedule = "Lịch hôm nay",
    coreHabits = "Thói quen",
    newTask = "Thêm việc mới",
    editTask = "Sửa công việc",
    taskHint = "Bạn muốn hoàn thành việc gì?",
    addFirstTask = "Thêm việc đầu tiên",
    createFirstHabit = "Tạo thói quen đầu tiên",
    thisWeek = "Tuần này",
    activeHabitsFormat = { count -> "THÓI QUEN • $count" },
    dayStreakSuffix = "ngày",
    aiPlannerTitle = "Gợi ý Lịch AI",
    addSelectedFormat = { count -> "Thêm đã chọn ($count)" },

    // Quick Move
    quickMoveHeader = "Vận động nhanh",
    spin = "Quay bài",
    spinAgain = "Đổi bài",
    startMove = "Bắt đầu",
    pause = "Tạm dừng",
    resume = "Tiếp tục",
    skipExercise = "Hoàn tất",
    logToJournalFitness = "Lưu vào Nhật ký (Thể chất)",
    loggedToJournal = "Đã lưu Nhật ký",

    // Focus & Breathing
    focusSprintMode = "Tập trung",
    boxBreathingMode = "Thở hộp",
    startFocus = "Tập trung",
    stop = "Dừng",
    reviewAndSave = "Xem lại & Lưu",
    breatheIn = "Hít vào",
    breatheHold = "Giữ nhịp",
    breatheOut = "Thở ra",

    // Journal & Voice
    journalInputHint = "Hôm nay bạn đã làm được gì?",
    voicePrompt = "Đọc nỗ lực (VD: 'Học tiếng Anh 30 phút sáng nay')",
    voiceListening = "Đang nghe...",
    quickExamplesLabel = "Chạm ví dụ nhanh:",
    quickExamples = listOf(
        "Học tiếng Anh 30 phút sáng nay",
        "Chạy bộ 25 phút chiều nay",
        "Code dự án 1 tiếng rưỡi tối nay"
    ),
    energyPulseLabel = "Năng lượng",
    energyHigh = "Mạnh",
    energySteady = "Ổn định",
    energyLow = "Nhẹ",
    daysAgoFormat = { d -> "$d ngày trước" },
    confirmEffort = "Xác nhận Nhật ký",
    saveLog = "Lưu nhật ký",
    reRecord = "Ghi âm lại",

    // Stats & Receipt
    statsTitle = "Thống kê",
    filterToday = "Hôm nay",
    filterWeek = "Tuần",
    filterAll = "Tất cả",
    taskCompletion = "Công việc",
    habitConsistency = "Thói quen",
    personalInsights = "Phân tích",
    activityHeatmap = "Bản đồ hoạt động",
    shareCard = "Xuất thẻ",
    dailyReceipt = "Hóa đơn ngày",
    saveToGallery = "Lưu ảnh",
    shareNow = "Chia sẻ",

    // Settings
    settingsHeader = "CÀI ĐẶT",
    settingsTitle = "Cài đặt",
    sectionPreferences = "TÙY CHỌN",
    sectionAboutPrivacy = "RIÊNG TƯ",
    sectionReminders = "NHẮC NHỞ",
    sectionData = "DỮ LIỆU",
    languageTitle = "Ngôn ngữ",
    languageSubtitle = "Đổi ngay giao diện & giọng nói",
    langVietnamese = "Tiếng Việt",
    langEnglish = "English",
    langSystem = "Hệ thống",
    startOfDayTitle = "Giờ bắt đầu ngày",
    startOfDaySubtitle = "Mốc đổi ngày & tính chuỗi",
    displayThemeTitle = "Giao diện",
    displayThemeSubtitle = "Chế độ Sáng hoặc Tối",
    themeLight = "Sáng",
    themeDark = "Tối",
    themeSystem = "Hệ thống",
    speechLanguageTitle = "Nhận diện giọng nói",
    speechLanguageSubtitle = "Tiếng Việt (vi-VN) • Trên máy",
    reduceAnimationsTitle = "Giảm chuyển động",
    reduceAnimationsSubtitle = "Hiệu ứng nhẹ nhàng, tiết kiệm pin",
    soundEffectsTitle = "Hiệu ứng âm thanh",
    soundEffectsSubtitle = "Âm thanh êm dịu (tự tắt khi máy im lặng)",
    soundLevelSoft = "Nhẹ",
    soundLevelBalanced = "Vừa",
    soundLevelCrisp = "Rõ",
    replayGuideTitle = "Hướng dẫn app",
    replayGuideSubtitle = "Xem lại giới thiệu nhanh",
    replayAction = "Xem lại",
    privacyBadge = "100% Ngoại tuyến • Không máy chủ",
    exportJson = "Xuất JSON",
    exportCsv = "Xuất CSV",
    wipeAllData = "Xóa toàn bộ dữ liệu",

    // Onboarding
    stepOfFormat = { cur, total -> "$cur / $total" },
    onboardingBadges = listOf("Hôm nay & Linh vật", "Xu & Trang phục", "Vận động & Tập trung", "Nhật ký Riêng tư"),
    onboardingTitles = listOf(
        "Góc Nhỏ Nỗ Lực Mỗi Ngày",
        "Kiếm Xu, Mặc Đẹp Cho Effy",
        "Vận Động & Tập Trung Nhanh",
        "Nhật Ký 100% Trên Máy"
    ),
    onboardingSubtitles = listOf(
        "Theo dõi công việc và thói quen gọn gàng bên cạnh linh vật sống động.",
        "Hoàn thành mục tiêu nhận Xu để mở khóa mũ, kính, phụ kiện và phông nền.",
        "Quay bài tập 60 giây tại chỗ, phiên tập trung sâu hoặc thở hộp thư giãn.",
        "Ghi âm giọng nói tiếng Việt ngoại tuyến và xuất Hóa đơn Nỗ lực cuối ngày."
    ),

    // AI Assistant & Coach
    aiCoachTitle = "Trợ lý AI",
    aiCoachEmptyTitle = "Trò chuyện cùng Effy AI",
    aiCoachEmptySubtitle = "Hỏi gợi ý lập kế hoạch, vượt trì hoãn hoặc duy trì thói quen hôm nay.",
    aiCoachInputHint = "Nhắn cho Trợ lý AI...",
    aiCoachQuickPrompts = listOf(
        "Lập kế hoạch 30 phút tập trung ngay bây giờ",
        "Gợi ý 1 thói quen buổi sáng nhẹ nhàng",
        "Làm sao quay lại nhịp độ sau ngày lỡ việc?"
    ),
    aiShareTodayContext = "Chia sẻ việc & thói quen hôm nay",
    aiClearChat = "Xóa chat",
    aiSend = "Gửi",
    aiStop = "Dừng",
    aiServerOnline = "Trực tuyến",
    aiServerOffline = "Ngoại tuyến",
    aiServerDisabled = "Đã tắt AI",
    aiChecking = "Đang kết nối...",
    aiSourceServer = "Gợi ý AI",
    aiSourceOffline = "Gợi ý ngoại tuyến",
    aiGenerating = "Đang tạo...",
    aiGenerate = "Tạo kế hoạch",
    aiPromptPlaceholder = "Bạn muốn lập kế hoạch gì? (VD: chạy 5km, học Kotlin)",
    aiFallbackNotice = "AI tạm thời ngoại tuyến — đang dùng gợi ý trên máy",
    aiStopAndOffline = "Dừng • Gợi ý nhanh",
    aiProposalPlanLabel = "KẾ HOẠCH GỢI Ý",
    aiSelectedCountFormat = { selected, total -> "Đã chọn $selected/$total" },
    aiQuickIdeas = listOf(
        "Chạy bộ 5km" to "Luyện chạy bộ 5km cho người mới",
        "Học Kotlin" to "Học Kotlin và làm ứng dụng mỗi ngày",
        "Ngủ ngon hơn" to "Cải thiện giấc ngủ và giảm căng thẳng",
        "Tập trung sâu" to "Phiên tập trung sâu hoàn thành dự án"
    ),
    aiItemTypeTask = "Công việc",
    aiItemTypeHabit = "Thói quen",
    aiDailyLabel = "Hằng ngày",
    aiDayShortLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN"),
    aiAddedToastFormat = { tasks, habits ->
        buildString {
            append("Đã thêm ")
            if (tasks > 0) append("$tasks việc")
            if (tasks > 0 && habits > 0) append(" & ")
            if (habits > 0) append("$habits thói quen")
            append(" vào Kế hoạch")
        }
    },
    aiTurnIntoPlan = "Tạo kế hoạch",
    aiCoachPlanTitle = "Kế hoạch từ Trợ lý AI",
    aiServerUrlTitle = "Địa chỉ máy chủ AI",
    aiServerUrlSubtitle = "Dùng IP LAN máy tính khi chạy trên điện thoại",
    aiServerUrlHint = "http://192.168.1.x:8000",
    aiTestConnection = "Kiểm tra kết nối",
    aiResetDefaultUrl = "Mặc định",
    aiConnectionOk = "Kết nối thành công",
    sectionAiAssistant = "TRỢ LÝ AI",
    aiEnableTitle = "Bật Trợ lý AI",
    aiEnableSubtitle = "Dùng Trợ lý AI trò chuyện và gợi ý lịch thông minh",
    aiShareContextTitle = "Gửi ngữ cảnh Việc & Thói quen",
    aiShareContextSubtitle = "Mặc định tắt. Không bao giờ gửi nội dung Nhật ký.",
    aiErrDisabled = "Trợ lý AI đang tắt trong Cài đặt.",
    aiErrInvalidUrl = "Cấu hình dịch vụ AI chưa hợp lệ.",
    aiErrUnauthorized = "Phiên kết nối hết hạn. Vui lòng thử lại.",
    aiErrPersonaNotFound = "Hồ sơ trợ lý AI tạm thời không khả dụng.",
    aiErrRateLimitedFormat = { sec ->
        if (sec != null) "Bạn hỏi quá nhanh/nhiều. Thử lại sau ${sec}s."
        else "Đạt giới hạn lượt hỏi. Vui lòng thử lại sau."
    },
    aiErrServerBusyFormat = { sec ->
        if (sec != null) "Hệ thống AI đang bận. Thử lại sau ${sec}s."
        else "Hệ thống AI đang bận. Vui lòng thử lại sau."
    },
    aiErrGenerationFailed = "Không tạo được câu trả lời. Hãy thử lại.",
    aiErrTimeout = "Hết thời gian chờ phản hồi. Hãy thử lại.",
    aiErrNetwork = "Hiện không kết nối được Trợ lý AI. Kiểm tra mạng và thử lại."
)
