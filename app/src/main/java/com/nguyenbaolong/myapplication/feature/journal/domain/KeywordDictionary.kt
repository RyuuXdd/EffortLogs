package com.nguyenbaolong.myapplication.feature.journal.domain

import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory

/**
 * Bilingual (English + Vietnamese) offline keyword dictionary for categorizing Effort Journal logs.
 * Uses Unicode-safe word boundary matching (`(?<![\p{L}\p{N}])...(?![\p{L}\p{N}])`) so Vietnamese
 * diacritics match accurately alongside English terms.
 */
object KeywordDictionary {

    val categoryKeywords: Map<ActivityCategory, List<String>> = mapOf(
        ActivityCategory.FITNESS to listOf(
            // English
            "gym", "workout", "work out", "exercise", "running", "run", "jogging", "jog",
            "swimming", "swim", "cycling", "cycle", "bike", "biking", "yoga", "pilates",
            "cardio", "pushup", "pushups", "pullup", "pullups", "fitness", "walk", "walking",
            "hike", "hiking", "lifting", "weights", "football", "soccer", "basketball",
            "badminton", "tennis", "stretching", "stretch", "squat", "squats", "plank",
            // Vietnamese (accented & unaccented)
            "tập gym", "tap gym", "chạy bộ", "chay bo", "chạy", "đi bộ", "di bo",
            "tập thể dục", "tap the duc", "thể dục", "the duc", "chống đẩy", "chong day",
            "hít đất", "hit dat", "giãn cơ", "gian co", "kéo giãn", "bơi", "bơi lội", "boi loi",
            "đạp xe", "dap xe", "cầu lông", "cau long", "đá bóng", "da bong", "bóng rổ", "bong ro",
            "vận động", "van dong", "leo núi", "leo nui", "tập bụng", "tap bung", "tập tay", "tập chân",
            "nhảy dây", "nhay day", "gập bụng", "gap bung"
        ),
        ActivityCategory.STUDY to listOf(
            // English
            "study", "studying", "read", "reading", "homework", "exam", "revision", "revise",
            "math", "mathematics", "physics", "chemistry", "biology", "history", "english",
            "lecture", "class", "course", "learn", "learning", "assignment", "tutorial",
            "code", "coding", "programming", "algorithm", "research", "paper", "quiz",
            "book", "library", "kotlin", "ielts", "toeic",
            // Vietnamese (accented & unaccented)
            "học", "hoc", "học bài", "hoc bai", "học tiếng anh", "hoc tieng anh", "tiếng anh", "tieng anh",
            "ôn thi", "on thi", "ôn bài", "on bai", "làm bài tập", "lam bai tap", "bài tập", "bai tap",
            "đọc sách", "doc sach", "sách", "lập trình", "lap trinh", "nghiên cứu", "nghien cuu",
            "nghe giảng", "nghe giang", "từ vựng", "tu vung", "toán", "vật lý", "hóa học",
            "khóa học", "khoa hoc", "thư viện", "thu vien", "luận văn", "luan van", "đồ án", "do an"
        ),
        ActivityCategory.WORK to listOf(
            // English
            "meeting", "sync", "standup", "client", "presentation", "report", "email",
            "emails", "project", "deploy", "deployment", "bug", "debugging", "feature",
            "office", "interview", "review", "pr", "pull request", "document", "documentation",
            "strategy", "planning", "call with team", "work", "working", "customer", "sales",
            // Vietnamese (accented & unaccented)
            "họp", "hop", "báo cáo", "bao cao", "dự án", "du an", "thiết kế", "thiet ke",
            "sửa lỗi", "sua loi", "fix bug", "gửi email", "gui email", "khách hàng", "khach hang",
            "thuyết trình", "thuyet trinh", "làm việc", "lam viec", "công việc", "cong viec",
            "phỏng vấn", "phong van", "văn phòng", "van phong", "kế hoạch", "ke hoach",
            "tài liệu", "tai lieu", "triển khai", "trien khai", "kiểm thử", "kiem thu", "bán hàng"
        ),
        ActivityCategory.PERSONAL to listOf(
            // English
            "meditate", "meditation", "cook", "cooking", "meal", "breakfast", "lunch", "dinner",
            "grocery", "shopping", "clean", "cleaning", "laundry", "dishes", "family",
            "call mom", "call dad", "nap", "sleep", "movie", "gaming", "game", "relax",
            "journal", "journaling", "skincare", "doctor", "dentist", "music", "guitar", "piano",
            // Vietnamese (accented & unaccented)
            "thiền", "thien", "thở", "thư giãn", "thu gian", "nấu ăn", "nau an", "nấu cơm", "nau com",
            "dọn nhà", "don nha", "dọn phòng", "don phong", "giặt đồ", "giat do", "rửa bát", "rua bat",
            "rửa chén", "mua đồ", "mua do", "đi chợ", "di cho", "siêu thị", "gia đình", "gia dinh",
            "gọi cho mẹ", "goi cho me", "gọi cho bố", "ngủ trưa", "ngu trua", "nghe nhạc", "nghe nhac",
            "xem phim", "chơi game", "choi game", "viết nhật ký", "viet nhat ky", "nhật ký",
            "chăm sóc da", "cham soc da", "đi khám", "di kham", "đọc truyện", "doc truyen", "uống nước"
        )
    )

    fun detectCategory(text: String): ActivityCategory {
        val lower = text.lowercase()
        var bestCategory = ActivityCategory.OTHER
        var maxMatches = 0

        for ((category, keywords) in categoryKeywords) {
            val count = keywords.count { kw ->
                val regex = Regex(
                    """(?<![\p{L}\p{N}])${Regex.escape(kw)}(?![\p{L}\p{N}])""",
                    RegexOption.IGNORE_CASE
                )
                regex.containsMatchIn(lower)
            }
            if (count > maxMatches) {
                maxMatches = count
                bestCategory = category
            }
        }
        return bestCategory
    }
}
