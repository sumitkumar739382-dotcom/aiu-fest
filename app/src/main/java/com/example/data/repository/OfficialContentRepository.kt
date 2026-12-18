package com.example.data.repository

import android.content.Context
import com.example.data.model.AboutInfo
import com.example.data.model.CommitteeMember
import com.example.data.model.ContingentInfo
import com.example.data.model.CoreCommitteeMember
import com.example.data.model.CulturalProcessionInfo
import com.example.data.model.FestivalDates
import com.example.data.model.FestivalInfo
import com.example.data.model.HowToReachInfo
import com.example.data.model.LogisticsInfo
import com.example.data.model.OfficialContact
import com.example.data.model.OfficialEventSpec
import com.example.data.model.DeveloperTeamMember
import com.example.data.model.FestCommittee
import com.example.data.model.OfficialFestContent
import com.example.data.model.OfficialVenueInfo
import com.example.data.model.OrganisingCommitteeInfo
import com.example.data.model.PaymentInfo
import com.example.data.model.RegistrationInfo
import com.example.data.model.SafetyAndRulesInfo
import com.example.data.model.TravelOption
import org.json.JSONArray
import org.json.JSONObject

class OfficialContentRepository(private val context: Context?) {

    val content: OfficialFestContent by lazy { loadFromAssets() }

    private fun loadFromAssets(): OfficialFestContent {
        val ctx = context ?: return OfficialFestContent()
        return runCatching {
            val raw = ctx.assets.open("aiu_unifest_content.json").bufferedReader().use { it.readText() }
            parseOfficialContent(JSONObject(raw))
        }.getOrElse { OfficialFestContent() }
    }

    companion object {
        fun parseOfficialContent(root: JSONObject): OfficialFestContent {
            val festObj = root.optJSONObject("festival") ?: JSONObject()
            val datesObj = festObj.optJSONObject("dates") ?: JSONObject()
            val festival = FestivalInfo(
                fullName = festObj.optString("fullName"),
                brandName = festObj.optString("brandName"),
                brandNameHindi = festObj.optString("brandNameHindi"),
                tagline = festObj.optNullableString("tagline"),
                dates = FestivalDates(
                    start = datesObj.optString("start"),
                    end = datesObj.optString("end"),
                    display = datesObj.optString("display")
                ),
                host = festObj.optString("host"),
                organiser = festObj.optString("organiser"),
                contactEmail = festObj.optString("contactEmail"),
                registrationPortal = festObj.optString("registrationPortal"),
                registrationManual = festObj.optString("registrationManual")
            )

            val contacts = root.optJSONArray("contacts").mapObjects { obj ->
                OfficialContact(
                    name = obj.optString("name"),
                    role = obj.optString("role"),
                    email = obj.optNullableString("email"),
                    phone = obj.optNullableString("phone")
                )
            }

            val venues = root.optJSONArray("venues").mapObjects { obj ->
                OfficialVenueInfo(
                    name = obj.optString("name"),
                    qrOnBrochure = obj.optBoolean("qrOnBrochure", false)
                )
            }

            val gates = root.optJSONArray("gates").toStringList()

            val htrObj = root.optJSONObject("howToReach") ?: JSONObject()
            val howToReach = HowToReachInfo(
                mainEntry = htrObj.optString("mainEntry"),
                options = htrObj.optJSONArray("options").mapObjects { obj ->
                    TravelOption(
                        from = obj.optString("from"),
                        distanceKm = obj.optInt("distanceKm", 0),
                        via = obj.optJSONArray("via").toStringList()
                    )
                }
            )

            val events = root.optJSONArray("events").mapObjects { obj ->
                OfficialEventSpec(
                    id = obj.optString("id"),
                    category = obj.optString("category"),
                    name = obj.optString("name"),
                    hindiName = obj.optNullableString("hindiName"),
                    maxParticipants = obj.optInt("maxParticipants", 0),
                    maxAccompanists = obj.optInt("maxAccompanists", 0),
                    maxTotal = obj.optInt("maxTotal", 0),
                    minMinutes = obj.optNullableInt("minMinutes"),
                    maxMinutes = obj.optNullableInt("maxMinutes"),
                    setupMinutes = obj.optNullableInt("setupMinutes"),
                    entriesPerUniversity = obj.optInt("entriesPerUniversity", 1),
                    rules = obj.optJSONArray("rules").toStringList(),
                    judging = obj.optJSONArray("judging").toStringList()
                )
            }

            val cpObj = root.optJSONObject("culturalProcession") ?: JSONObject()
            val culturalProcession = CulturalProcessionInfo(
                note = cpObj.optString("note"),
                types = cpObj.optJSONArray("types").toStringList(),
                rules = cpObj.optJSONArray("rules").toStringList()
            )

            val eligibility = root.optJSONArray("eligibility").toStringList()

            val contObj = root.optJSONObject("contingent") ?: JSONObject()
            val contingent = ContingentInfo(
                maxStrength = contObj.optInt("maxStrength", 0),
                composition = contObj.optString("composition"),
                notes = contObj.optJSONArray("notes").toStringList()
            )

            val regObj = root.optJSONObject("registration") ?: JSONObject()
            val payObj = regObj.optJSONObject("payment") ?: JSONObject()
            val registration = RegistrationInfo(
                provisionalDeadline = regObj.optString("provisionalDeadline"),
                detailedEntryDeadline = regObj.optString("detailedEntryDeadline"),
                feePerIndividualINR = regObj.optInt("feePerIndividualINR", 0),
                feeAppliesTo = regObj.optString("feeAppliesTo"),
                cautionDepositINR = regObj.optInt("cautionDepositINR", 0),
                cautionDepositNote = regObj.optString("cautionDepositNote"),
                payment = PaymentInfo(
                    mode = payObj.optString("mode"),
                    bank = payObj.optString("bank"),
                    accountName = payObj.optString("accountName"),
                    branch = payObj.optString("branch"),
                    accountNumber = payObj.optString("accountNumber"),
                    micr = payObj.optString("micr"),
                    ifsc = payObj.optString("ifsc")
                ),
                steps = regObj.optJSONArray("steps").toStringList(),
                checklist = regObj.optJSONArray("checklist").toStringList()
            )

            val logObj = root.optJSONObject("logistics") ?: JSONObject()
            val logistics = LogisticsInfo(
                idCard = logObj.optString("idCard"),
                travel = logObj.optString("travel"),
                food = logObj.optString("food"),
                accommodation = logObj.optString("accommodation"),
                clothing = logObj.optString("clothing"),
                photos = logObj.optString("photos")
            )

            val safetyObj = root.optJSONObject("safetyAndRules") ?: JSONObject()
            val safetyAndRules = SafetyAndRulesInfo(
                medical = safetyObj.optJSONArray("medical").toStringList(),
                discipline = safetyObj.optJSONArray("discipline").toStringList(),
                props = safetyObj.optString("props"),
                disqualification = safetyObj.optString("disqualification"),
                newItems = safetyObj.optString("newItems")
            )

            val judgmentAndAppeals = root.optJSONArray("judgmentAndAppeals").toStringList()

            val aboutObj = root.optJSONObject("about") ?: JSONObject()
            val about = AboutInfo(
                aiu = aboutObj.optString("aiu"),
                bhu = aboutObj.optString("bhu")
            )

            val commObj = root.optJSONObject("organisingCommittee") ?: JSONObject()
            val organisingCommittee = OrganisingCommitteeInfo(
                patron = commObj.optJSONObject("patron").toCommitteeMember(),
                jointSecretary = commObj.optJSONObject("jointSecretary").toCommitteeMember(),
                culturalCoordinator = commObj.optJSONObject("culturalCoordinator").toCommitteeMember(),
                organisingSecretary = commObj.optJSONObject("organisingSecretary").toCommitteeMember(),
                members = commObj.optJSONArray("members").mapObjects { it.toCommitteeMember() },
                coreCommittee = commObj.optJSONArray("coreCommittee").mapObjects { obj ->
                    CoreCommitteeMember(
                        name = obj.optString("name"),
                        department = obj.optString("department"),
                        responsibility = obj.optString("responsibility")
                    )
                }
            )

            return OfficialFestContent(
                source = root.optString("_source"),
                festival = festival,
                contacts = contacts,
                venues = venues,
                gates = gates,
                howToReach = howToReach,
                events = events,
                culturalProcession = culturalProcession,
                eligibility = eligibility,
                contingent = contingent,
                registration = registration,
                logistics = logistics,
                safetyAndRules = safetyAndRules,
                judgmentAndAppeals = judgmentAndAppeals,
                about = about,
                organisingCommittee = organisingCommittee,
                festCommittees = root.optJSONArray("festCommittees").mapObjects { obj ->
                    FestCommittee(
                        name = obj.optString("name"),
                        chairperson = obj.optNullableString("chairperson").orEmpty(),
                        coChairperson = obj.optNullableString("coChairperson").orEmpty(),
                        members = obj.optJSONArray("members").toStringList()
                    )
                },
                developerTeam = root.optJSONArray("developerTeam").mapObjects {
                    DeveloperTeamMember(
                        name = it.optString("name"),
                        details = it.optString("details")
                    )
                }
            )
        }

        private fun JSONObject?.toCommitteeMember(): CommitteeMember =
            if (this == null) CommitteeMember()
            else CommitteeMember(name = optString("name"), role = optString("role"))

        private fun JSONObject.optNullableString(key: String): String? =
            if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

        private fun JSONObject.optNullableInt(key: String): Int? =
            if (!has(key) || isNull(key)) null else optInt(key)

        private fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            return buildList {
                for (i in 0 until length()) {
                    add(getString(i))
                }
            }
        }

        private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
            if (this == null) return emptyList()
            return buildList {
                for (i in 0 until length()) {
                    add(transform(getJSONObject(i)))
                }
            }
        }
    }
}
