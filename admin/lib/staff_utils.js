const crypto = require("node:crypto");

const INTERNAL_DOMAIN = "aiuBHU.internal";
const VALID_ROLES = new Set(["official", "organiser", "developer"]);
const VALID_GROUPS = new Set(["bhu", "official", "kcc"]);

function normalizePart(raw) {
  return String(raw || "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9.]/g, "");
}

function defaultRoleForGroup(group) {
  switch (String(group || "").trim().toLowerCase()) {
    case "kcc":
      return "developer";
    case "bhu":
      return "organiser";
    case "official":
      return "official";
    default:
      throw new Error(`Invalid group '${group}'. Expected 'bhu', 'official', or 'kcc'.`);
  }
}

function generateStaffIdentity(name, detail, group, overrideRole) {
  const normGroup = String(group || "").trim().toLowerCase();
  if (!VALID_GROUPS.has(normGroup)) {
    throw new Error(`Invalid group '${group}'. Expected 'bhu', 'official', or 'kcc'.`);
  }
  const namePart = normalizePart(name);
  if (!namePart) {
    throw new Error(`Cannot derive User ID from empty name '${name}'.`);
  }
  const suffixPart = normGroup === "kcc" ? "kcc" : normalizePart(detail);
  if (!suffixPart) {
    throw new Error(`Detail (position for 'bhu' or university for 'official') is required for '${name}'.`);
  }
  const localId = `${namePart}_${suffixPart}`;
  if (!/^[a-z0-9._-]{2,64}$/.test(localId)) {
    throw new Error(`Normalized User ID '${localId}' is invalid (must be 2-64 chars a-z, 0-9, ., _, -).`);
  }
  const role = overrideRole ? String(overrideRole).trim().toLowerCase() : defaultRoleForGroup(normGroup);
  if (!VALID_ROLES.has(role)) {
    throw new Error(`Invalid role '${role}'. Expected official, organiser, or developer.`);
  }
  return {
    localId,
    email: `${localId}@${INTERNAL_DOMAIN}`,
    role,
  };
}

function resolveAuthEmail(userIdOrEmail) {
  const trimmed = String(userIdOrEmail || "").trim();
  if (!trimmed) {
    throw new Error("User ID is required.");
  }
  let local = trimmed;
  if (trimmed.includes("@")) {
    const at = trimmed.indexOf("@");
    const domain = trimmed.slice(at + 1);
    if (domain.toLowerCase() !== INTERNAL_DOMAIN.toLowerCase()) {
      throw new Error(`Unexpected domain '${domain}'. Expected '@${INTERNAL_DOMAIN}'.`);
    }
    local = trimmed.slice(0, at);
  }
  local = local.toLowerCase();
  if (!/^[a-z0-9._-]{2,64}$/.test(local)) {
    throw new Error(`Invalid Staff User ID '${local}'.`);
  }
  return {
    localId: local,
    email: `${local}@${INTERNAL_DOMAIN}`,
  };
}

function generateRandomTempPassword(length = 10) {
  const actualLength = Math.max(10, length);
  const upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
  const lower = "abcdefghjkmnpqrstuvwxyz";
  const digits = "23456789";
  const symbols = "@#$%&*";
  const all = upper + lower + digits + symbols;

  const chars = [
    upper[crypto.randomInt(upper.length)],
    lower[crypto.randomInt(lower.length)],
    digits[crypto.randomInt(digits.length)],
    symbols[crypto.randomInt(symbols.length)],
  ];
  for (let i = chars.length; i < actualLength; i++) {
    chars.push(all[crypto.randomInt(all.length)]);
  }
  // Fisher-Yates shuffle with CSPRNG
  for (let i = chars.length - 1; i > 0; i--) {
    const j = crypto.randomInt(i + 1);
    [chars[i], chars[j]] = [chars[j], chars[i]];
  }
  return chars.join("");
}

function parseCsvLine(line) {
  const out = [];
  let cur = "";
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (inQuotes) {
      if (ch === '"' && line[i + 1] === '"') {
        cur += '"';
        i++;
      } else if (ch === '"') {
        inQuotes = false;
      } else {
        cur += ch;
      }
    } else if (ch === '"') {
      inQuotes = true;
    } else if (ch === ",") {
      out.push(cur.trim());
      cur = "";
    } else {
      cur += ch;
    }
  }
  out.push(cur.trim());
  return out;
}

function parseStaffCsv(csvContent) {
  const clean = String(csvContent || "").replace(/^\uFEFF/, "");
  const lines = clean
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l.length > 0 && !l.startsWith("#"));
  if (lines.length < 2) {
    throw new Error("CSV must include a header row and at least one staff row.");
  }
  const headers = parseCsvLine(lines[0]).map((h) => h.toLowerCase());
  const idxOf = (col) => headers.indexOf(col);
  const nameIdx = idxOf("name");
  const groupIdx = idxOf("group");
  const detailIdx = idxOf("detail");
  const roleIdx = idxOf("role");
  const displayIdx = idxOf("displayname");

  if (nameIdx < 0 || groupIdx < 0) {
    throw new Error("CSV headers must contain at least 'name' and 'group'.");
  }

  return lines.slice(1).map((line, i) => {
    const cols = parseCsvLine(line);
    const name = cols[nameIdx] || "";
    const group = cols[groupIdx] || "";
    const detail = detailIdx >= 0 ? cols[detailIdx] || "" : "";
    const role = roleIdx >= 0 && cols[roleIdx] ? cols[roleIdx] : undefined;
    const displayName = displayIdx >= 0 && cols[displayIdx] ? cols[displayIdx] : name;
    const identity = generateStaffIdentity(name, detail, group, role);
    return {
      rowNumber: i + 2,
      displayName: displayName.trim() || identity.localId,
      group,
      ...identity,
    };
  });
}

function checkLastDeveloperRemoval(activeDeveloperUids, targetUid, willRemainActiveDeveloper) {
  const currentlyActive = activeDeveloperUids.includes(targetUid);
  if (!currentlyActive || willRemainActiveDeveloper) {
    return { allowed: true };
  }
  const remaining = activeDeveloperUids.filter((u) => u !== targetUid);
  if (remaining.length === 0) {
    return {
      allowed: false,
      reason: "Refused: cannot disable, demote, or delete the last active developer account.",
    };
  }
  return { allowed: true, remainingActiveUids: remaining };
}

module.exports = {
  INTERNAL_DOMAIN,
  VALID_ROLES,
  VALID_GROUPS,
  normalizePart,
  defaultRoleForGroup,
  generateStaffIdentity,
  resolveAuthEmail,
  generateRandomTempPassword,
  parseStaffCsv,
  checkLastDeveloperRemoval,
};
