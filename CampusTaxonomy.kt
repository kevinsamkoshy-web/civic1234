package com.example.data.model

data class FaqEntry(
    val question: String,
    val answer: String,
    val section: String
)

data class CampusInfoSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val items: List<Pair<String, String>>,
    val isPlaceholderContact: Boolean = false
)

object CampusTaxonomy {

    val complaintCategories: List<String> = listOf(
        "Classroom facilities",
        "Laboratory equipment",
        "Library facilities",
        "Hostel facilities",
        "Canteen and food services",
        "Drinking water",
        "Washrooms and sanitation",
        "Electrical problems",
        "Internet and Wi-Fi",
        "Computer and network issues",
        "Projector and smart classroom",
        "Furniture and benches",
        "Campus cleanliness",
        "Waste management",
        "Roads and pathways",
        "Parking facilities",
        "Transportation",
        "Sports facilities",
        "Playground",
        "Security concerns",
        "Ragging or harassment concerns",
        "Accessibility issues",
        "Department-related issues",
        "Examination-related issues",
        "Administrative services",
        "Other issues"
    )

    val departments: List<String> = listOf(
        "Civil Engineering",
        "Mechanical Engineering",
        "Electrical and Electronics Engineering",
        "Electronics and Communication Engineering",
        "Computer Science and Engineering",
        "Other departments",
        "General Administration",
        "Hostel Administration",
        "Library Administration",
        "Maintenance Department"
    )

    val academicDepartments: List<String> = listOf(
        "Civil Engineering",
        "Mechanical Engineering",
        "Electrical and Electronics Engineering",
        "Electronics and Communication Engineering",
        "Computer Science and Engineering",
        "Chemical Engineering",
        "Architecture",
        "Master of Computer Applications",
        "Other departments"
    )

    val semesters: List<String> = listOf("S1", "S2", "S3", "S4", "S5", "S6", "S7", "S8", "M.Tech / MCA")

    val priorities: List<String> = listOf("Low", "Medium", "High", "Urgent")

    val complaintStatuses: List<String> = listOf(
        "Submitted",
        "Under Review",
        "Assigned",
        "In Progress",
        "Waiting for Information",
        "Resolved",
        "Closed",
        "Reopened"
    )

    val pendingStatuses: Set<String> = setOf(
        "Submitted",
        "Under Review",
        "Assigned",
        "Waiting for Information"
    )

    val resolvedStatuses: Set<String> = setOf("Resolved", "Closed")

    val suggestionCategories: List<String> = listOf(
        "Campus improvement suggestions",
        "Academic suggestions",
        "Infrastructure suggestions",
        "Canteen suggestions",
        "Library suggestions",
        "Event suggestions",
        "Environmental suggestions",
        "Technology improvement ideas",
        "Other suggestions"
    )

    val suggestionStatuses: List<String> = listOf(
        "Pending Review",
        "Under Consideration",
        "Approved",
        "Implemented",
        "Declined"
    )

    val announcementPriorities: List<String> = listOf("Normal", "Important", "Urgent")

    val campusBuildings: List<String> = listOf(
        "Main Academic Block",
        "Civil & Architecture Block",
        "Mechanical Engineering Block",
        "EEE & ECE Block",
        "Computer Science & IT Block",
        "Central Library",
        "Auditorium / Seminar Complex",
        "Men's Hostel",
        "Ladies' Hostel",
        "Main Canteen & Food Court",
        "Sports Complex & Playground",
        "Campus Grounds & Pathways"
    )

    val campusInfoSections: List<CampusInfoSection> = listOf(
        CampusInfoSection(
            id = "contacts",
            title = "Important Campus Contacts",
            subtitle = "Placeholder directory — verify official numbers with TKM College of Engineering",
            isPlaceholderContact = true,
            items = listOf(
                "Main Office / Reception" to "[Placeholder: +91-474-XXXXXXX — Verify with College]",
                "Student Grievance Cell" to "[Placeholder: grievance-cell@example.edu — Verify with College]",
                "Campus Maintenance Helpdesk" to "[Placeholder: maintenance@example.edu — Verify with College]",
                "IT & Network Support" to "[Placeholder: it-support@example.edu — Verify with College]",
                "Examination Cell" to "[Placeholder: exam-cell@example.edu — Verify with College]"
            )
        ),
        CampusInfoSection(
            id = "emergency",
            title = "Emergency Contact Information",
            subtitle = "Placeholder emergency contacts — confirm active campus extension numbers",
            isPlaceholderContact = true,
            items = listOf(
                "Campus Security Gate" to "[Placeholder: Security Desk — Verify local extension]",
                "Anti-Ragging Helpline" to "[Placeholder: Anti-Ragging Squad — Verify official number]",
                "Medical / First-Aid Room" to "[Placeholder: Campus Health Centre — Verify extension]",
                "National Emergency (India)" to "112 (Standard Emergency Helpline)",
                "UGC Anti-Ragging Helpline" to "1800-180-5522 (National Helpline — Verify availability)"
            )
        ),
        CampusInfoSection(
            id = "departments",
            title = "Department Information",
            subtitle = "Academic & support units connected to Civic Pulse",
            items = listOf(
                "Civil Engineering" to "Structural, Geo-technical, Environmental & Surveying Labs",
                "Mechanical Engineering" to "Workshops, Thermal Labs, CAD/CAM & Fluid Mechanics",
                "Electrical & Electronics (EEE)" to "Power Systems, Machines Lab & High Voltage Wing",
                "Electronics & Communication (ECE)" to "VLSI, Embedded Systems & Communication Labs",
                "Computer Science (CSE)" to "Programming Labs, Smart Classrooms & Campus Network",
                "General & Maintenance Units" to "Electrical, Plumbing, Sanitation, Roads & Campus Upkeep"
            )
        ),
        CampusInfoSection(
            id = "facilities",
            title = "Campus Facilities",
            subtitle = "Academic, wellness, and student support infrastructure",
            items = listOf(
                "Smart Classrooms & Seminar Halls" to "Projector-equipped lecture halls and department auditoriums",
                "Computing & Wi-Fi Zones" to "Campus academic Wi-Fi and centralized computing centres",
                "Drinking Water & Sanitation" to "Filtered water stations and block-wise restroom facilities",
                "Sports & Playground" to "Outdoor ground, indoor courts, and gymnasium facilities",
                "Accessibility Support" to "Ramps, railings, and accessible washroom facilities"
            )
        ),
        CampusInfoSection(
            id = "library",
            title = "Library Information",
            subtitle = "Central Library & Digital Resource Centre",
            items = listOf(
                "Working Hours" to "[Placeholder: Mon–Sat, verify semester timings with Library Admin]",
                "Services" to "Book lending, Reference section, IEEE/Springer digital access, Reading Hall",
                "Issue Reporting" to "Use category 'Library facilities' for seating, AC, Wi-Fi, or book access issues"
            )
        ),
        CampusInfoSection(
            id = "hostel",
            title = "Hostel Information",
            subtitle = "Men's & Ladies' Hostel Administration",
            items = listOf(
                "Scope" to "Room electricals, plumbing, drinking water, Wi-Fi, mess & sanitation",
                "Hostel Office" to "[Placeholder: Warden / Resident Tutor Contact — Verify with Hostel Admin]",
                "Urgent Repairs" to "Select Priority 'High' or 'Urgent' for water outage or electrical hazards"
            )
        ),
        CampusInfoSection(
            id = "canteen",
            title = "Canteen Information",
            subtitle = "Campus Canteen & Food Court Services",
            items = listOf(
                "Quality & Hygiene" to "Report food quality, hygiene, drinking water, or seating issues directly",
                "Suggestions" to "Use the Suggestion Portal ('Canteen suggestions') for menu or timing ideas",
                "Operating Hours" to "[Placeholder: Verify weekday & weekend canteen hours on campus noticeboard]"
            )
        ),
        CampusInfoSection(
            id = "transport",
            title = "Transport Information",
            subtitle = "College Bus Routes & Campus Parking",
            items = listOf(
                "College Bus Services" to "[Placeholder: Route schedule & transport coordinator — Verify with Office]",
                "Parking Zones" to "Designated student two-wheeler and four-wheeler campus parking areas",
                "Location" to "Karicode, Kollam, Kerala — verify local bus & rail timings via official notices"
            )
        )
    )

    val faqs: List<FaqEntry> = listOf(
        FaqEntry(
            question = "How do I report a campus issue on Civic Pulse?",
            answer = "Sign in with your Google account, open 'Report Issue', fill in the title, category, building, room, description, and priority, optionally attach a photo, and tap Submit. You will receive a unique tracking ID such as TKM-2026-0001.",
            section = "Reporting"
        ),
        FaqEntry(
            question = "How can I track the progress of my complaint?",
            answer = "Open 'Track' from the navigation menu and enter your Complaint ID (e.g., TKM-2026-0001) or tap any complaint card in your dashboard to view its full status timeline and department updates.",
            section = "Tracking"
        ),
        FaqEntry(
            question = "Can I report sensitive issues anonymously?",
            answer = "Yes. Enable the 'Anonymous reporting' toggle when submitting a complaint. Your identity is hidden from department display names while your account remains securely verified for tracking and status notifications.",
            section = "Privacy"
        ),
        FaqEntry(
            question = "What do the different complaint statuses mean?",
            answer = "Submitted -> Under Review -> Assigned -> In Progress -> Resolved -> Closed. If staff need clarification, the status changes to 'Waiting for Information' so you can add extra details. If an issue recurs, you can reopen a resolved complaint.",
            section = "Tracking"
        ),
        FaqEntry(
            question = "How do I add more details or photos after submitting?",
            answer = "Open the complaint detail page and use the 'Add Follow-up Information' box at the bottom of the timeline to message the assigned department.",
            section = "Tracking"
        ),
        FaqEntry(
            question = "Where can I submit improvement ideas that are not urgent problems?",
            answer = "Use the 'Suggestions' tab to submit academic, canteen, library, environmental, event, or technology ideas and track their review status.",
            section = "Suggestions"
        ),
        FaqEntry(
            question = "Is this an officially approved TKM College of Engineering portal?",
            answer = "No. Civic Pulse is a student-developed smart campus portal prototype created for TKM College of Engineering students. Official contact numbers and schedules are clearly marked as placeholders until verified by the college.",
            section = "General"
        ),
        FaqEntry(
            question = "How is my account secured and how do I change my password?",
            answer = "Civic Pulse uses Google Sign-In via Android Credential Manager and never stores passwords inside the app. You can manage your password and two-step verification from your Google Account Security page in Profile.",
            section = "Account"
        )
    )
}
