package com.example.data.model

data class FestivalDates(
    val start: String = "",
    val end: String = "",
    val display: String = ""
)

data class FestivalInfo(
    val fullName: String = "",
    val brandName: String = "",
    val brandNameHindi: String = "",
    val tagline: String? = null,
    val dates: FestivalDates = FestivalDates(),
    val host: String = "",
    val organiser: String = "",
    val contactEmail: String = "",
    val registrationPortal: String = "",
    val registrationManual: String = ""
)

data class OfficialContact(
    val name: String = "",
    val role: String = "",
    val email: String? = null,
    val phone: String? = null
)

data class OfficialVenueInfo(
    val name: String = "",
    val qrOnBrochure: Boolean = false
)

data class TravelOption(
    val from: String = "",
    val distanceKm: Int = 0,
    val via: List<String> = emptyList()
)

data class HowToReachInfo(
    val mainEntry: String = "",
    val options: List<TravelOption> = emptyList()
)

data class OfficialEventSpec(
    val id: String = "",
    val category: String = "",
    val name: String = "",
    val hindiName: String? = null,
    val maxParticipants: Int = 0,
    val maxAccompanists: Int = 0,
    val maxTotal: Int = 0,
    val minMinutes: Int? = null,
    val maxMinutes: Int? = null,
    val setupMinutes: Int? = null,
    val entriesPerUniversity: Int = 1,
    val rules: List<String> = emptyList(),
    val judging: List<String> = emptyList()
)

data class CulturalProcessionInfo(
    val note: String = "",
    val types: List<String> = emptyList(),
    val rules: List<String> = emptyList()
)

data class ContingentInfo(
    val maxStrength: Int = 0,
    val composition: String = "",
    val notes: List<String> = emptyList()
)

data class PaymentInfo(
    val mode: String = "",
    val bank: String = "",
    val accountName: String = "",
    val branch: String = "",
    val accountNumber: String = "",
    val micr: String = "",
    val ifsc: String = ""
)

data class RegistrationInfo(
    val provisionalDeadline: String = "",
    val detailedEntryDeadline: String = "",
    val feePerIndividualINR: Int = 0,
    val feeAppliesTo: String = "",
    val cautionDepositINR: Int = 0,
    val cautionDepositNote: String = "",
    val payment: PaymentInfo = PaymentInfo(),
    val steps: List<String> = emptyList(),
    val checklist: List<String> = emptyList()
)

data class LogisticsInfo(
    val idCard: String = "",
    val travel: String = "",
    val food: String = "",
    val accommodation: String = "",
    val clothing: String = "",
    val photos: String = ""
)

data class SafetyAndRulesInfo(
    val medical: List<String> = emptyList(),
    val discipline: List<String> = emptyList(),
    val props: String = "",
    val disqualification: String = "",
    val newItems: String = ""
)

data class AboutInfo(
    val aiu: String = "",
    val bhu: String = ""
)

data class CommitteeMember(
    val name: String = "",
    val role: String = ""
)

data class CoreCommitteeMember(
    val name: String = "",
    val department: String = "",
    val responsibility: String = ""
)

data class OrganisingCommitteeInfo(
    val patron: CommitteeMember = CommitteeMember(),
    val jointSecretary: CommitteeMember = CommitteeMember(),
    val culturalCoordinator: CommitteeMember = CommitteeMember(),
    val organisingSecretary: CommitteeMember = CommitteeMember(),
    val members: List<CommitteeMember> = emptyList(),
    val coreCommittee: List<CoreCommitteeMember> = emptyList()
)

data class FestCommittee(
    val name: String = "",
    val chairperson: String = "",
    val coChairperson: String = "",
    val members: List<String> = emptyList()
)

data class DeveloperTeamMember(
    val name: String = "",
    val details: String = ""
)

data class OfficialFestContent(
    val source: String = "",
    val festival: FestivalInfo = FestivalInfo(),
    val contacts: List<OfficialContact> = emptyList(),
    val venues: List<OfficialVenueInfo> = emptyList(),
    val gates: List<String> = emptyList(),
    val howToReach: HowToReachInfo = HowToReachInfo(),
    val events: List<OfficialEventSpec> = emptyList(),
    val culturalProcession: CulturalProcessionInfo = CulturalProcessionInfo(),
    val eligibility: List<String> = emptyList(),
    val contingent: ContingentInfo = ContingentInfo(),
    val registration: RegistrationInfo = RegistrationInfo(),
    val logistics: LogisticsInfo = LogisticsInfo(),
    val safetyAndRules: SafetyAndRulesInfo = SafetyAndRulesInfo(),
    val judgmentAndAppeals: List<String> = emptyList(),
    val about: AboutInfo = AboutInfo(),
    val organisingCommittee: OrganisingCommitteeInfo = OrganisingCommitteeInfo(),
    val festCommittees: List<FestCommittee> = emptyList(),
    val developerTeam: List<DeveloperTeamMember> = emptyList()
)
