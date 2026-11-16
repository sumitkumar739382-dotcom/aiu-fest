const test = require("node:test");
const assert = require("node:assert/strict");
const {
  INTERNAL_DOMAIN,
  normalizePart,
  generateStaffIdentity,
  resolveAuthEmail,
  generateRandomTempPassword,
  parseStaffCsv,
  checkLastDeveloperRemoval,
} = require("./lib/staff_utils");

test("normalizePart strips spaces, punctuation and lowercases", () => {
  assert.equal(normalizePart("Dr. Meenakshi! "), "dr.meenakshi");
  assert.equal(normalizePart("Stage Coordinator #1"), "stagecoordinator1");
});

test("generateStaffIdentity formats BHU, official, and KCC IDs with @aiuBHU.internal", () => {
  const bhu = generateStaffIdentity("Ananya", "Stage Coordinator", "bhu");
  assert.equal(bhu.localId, "ananya_stagecoordinator");
  assert.equal(bhu.email, `ananya_stagecoordinator@${INTERNAL_DOMAIN}`);
  assert.equal(bhu.role, "organiser");

  const official = generateStaffIdentity("Dr. Meenakshi", "University of Delhi", "official");
  assert.equal(official.localId, "dr.meenakshi_universityofdelhi");
  assert.equal(official.email, `dr.meenakshi_universityofdelhi@${INTERNAL_DOMAIN}`);
  assert.equal(official.role, "official");

  const kcc = generateStaffIdentity("Sumit Kumar", "", "kcc");
  assert.equal(kcc.localId, "sumitkumar_kcc");
  assert.equal(kcc.email, `sumitkumar_kcc@${INTERNAL_DOMAIN}`);
  assert.equal(kcc.role, "developer");
});

test("resolveAuthEmail accepts bare user ID or full domain case-insensitively", () => {
  assert.deepEqual(resolveAuthEmail("Ananya_StageCoordinator"), {
    localId: "ananya_stagecoordinator",
    email: `ananya_stagecoordinator@${INTERNAL_DOMAIN}`,
  });
  assert.deepEqual(resolveAuthEmail("ANANYA_STAGECOORDINATOR@aiubhu.INTERNAL"), {
    localId: "ananya_stagecoordinator",
    email: `ananya_stagecoordinator@${INTERNAL_DOMAIN}`,
  });
  assert.throws(() => resolveAuthEmail("user@gmail.com"));
});

test("generateRandomTempPassword creates 10+ char mixed-complexity temp passwords", () => {
  const p1 = generateRandomTempPassword(10);
  const p2 = generateRandomTempPassword(10);
  assert.equal(p1.length, 10);
  assert.notEqual(p1, p2);
  assert.match(p1, /[A-Z]/);
  assert.match(p1, /[a-z]/);
  assert.match(p1, /[0-9]/);
});

test("parseStaffCsv parses BHU, official, and KCC CSV rows", () => {
  const csv = "\uFEFFname,group,detail,role,displayName\n\"Ananya\",bhu,\"Stage Coordinator\",organiser,\"Ananya Tiwari\"\n\"Kiran\",official,\"University of Calcutta\",,\"Prof. Kiran\"\n";
  const rows = parseStaffCsv(csv);
  assert.equal(rows.length, 2);
  assert.equal(rows[0].localId, "ananya_stagecoordinator");
  assert.equal(rows[1].localId, "kiran_universityofcalcutta");
  assert.equal(rows[1].role, "official");
});

test("checkLastDeveloperRemoval refuses disabling/deleting the last active developer", () => {
  const singleDev = checkLastDeveloperRemoval(["dev-1"], "dev-1", false);
  assert.equal(singleDev.allowed, false);
  assert.match(singleDev.reason, /last active developer/i);

  const twoDevs = checkLastDeveloperRemoval(["dev-1", "dev-2"], "dev-1", false);
  assert.equal(twoDevs.allowed, true);
  assert.deepEqual(twoDevs.remainingActiveUids, ["dev-2"]);
});
