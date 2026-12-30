const MOBILE_UA =
  "Mozilla/5.0 (Linux; Android 14; Redmi Note 9 Pro Max) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36";
const DESKTOP_UA =
  "Mozilla/5.0 (X11; Linux aarch64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36";
const MOBILE_ZOOM = 1.25;  // 500px window / 1.25 = 400px CSS mobile viewport
const DESKTOP_ZOOM = 0.55; // 500px window / 0.55 = ~910px CSS desktop viewport
const GLOBAL_RULE_ID = 1;
const DESKTOP_RULE_ID = 2;
const ALL_TYPES = [
  "main_frame",
  "sub_frame",
  "xmlhttprequest",
  "script",
  "stylesheet",
  "image",
  "font",
  "other",
];

async function getDesktopHosts() {
  const { desktopHosts = [] } = await chrome.storage.local.get("desktopHosts");
  return new Set(desktopHosts);
}

async function saveDesktopHosts(set) {
  await chrome.storage.local.set({ desktopHosts: Array.from(set).sort() });
}

function hostOf(url) {
  try {
    const u = new URL(url);
    if (u.protocol !== "http:" && u.protocol !== "https:") return null;
    return u.hostname;
  } catch {
    return null;
  }
}

async function syncRules() {
  const desktopHosts = await getDesktopHosts();
  const excluded = Array.from(desktopHosts);
  const existing = await chrome.declarativeNetRequest.getDynamicRules();
  const removeRuleIds = existing.map((r) => r.id);

  const condition = {
    urlFilter: "*",
    resourceTypes: ALL_TYPES,
  };
  if (excluded.length > 0) {
    condition.excludedRequestDomains = excluded;
  }

  const addRules = [
    {
      id: GLOBAL_RULE_ID,
      priority: 1,
      action: {
        type: "modifyHeaders",
        requestHeaders: [
          { header: "User-Agent", operation: "set", value: MOBILE_UA },
          { header: "Sec-CH-UA-Mobile", operation: "set", value: "?1" },
          { header: "Sec-CH-UA-Platform", operation: "set", value: '"Android"' },
        ],
      },
      condition,
    },
  ];

  if (excluded.length > 0) {
    addRules.push({
      id: DESKTOP_RULE_ID,
      priority: 2,
      action: {
        type: "modifyHeaders",
        requestHeaders: [
          { header: "User-Agent", operation: "set", value: DESKTOP_UA },
          { header: "Sec-CH-UA-Mobile", operation: "set", value: "?0" },
          { header: "Sec-CH-UA-Platform", operation: "set", value: '"Linux"' },
        ],
      },
      condition: {
        requestDomains: excluded,
        resourceTypes: ALL_TYPES,
      },
    });
  }

  await chrome.declarativeNetRequest.updateDynamicRules({
    removeRuleIds,
    addRules,
  });
}

async function updateTabUI(tabId, url) {
  const host = hostOf(url);
  if (!host) {
    await chrome.action.setBadgeText({ tabId, text: "" });
    return;
  }
  const desktopHosts = await getDesktopHosts();
  const isDesktop = desktopHosts.has(host);
  await chrome.action.setBadgeText({ tabId, text: isDesktop ? "D" : "M" });
  await chrome.action.setBadgeBackgroundColor({
    tabId,
    color: isDesktop ? "#1a73e8" : "#6750a4",
  });
  await chrome.action.setTitle({
    tabId,
    title: isDesktop
      ? `Desktop site (${host}) — tap for Mobile`
      : `Mobile view (${host}) — tap for Desktop`,
  });
  try {
    await chrome.tabs.setZoom(tabId, isDesktop ? DESKTOP_ZOOM : MOBILE_ZOOM);
  } catch {
    // Ignore chrome:// and restricted pages
  }
}

chrome.runtime.onInstalled.addListener(async () => {
  await syncRules();
});

chrome.runtime.onStartup.addListener(async () => {
  await syncRules();
});

chrome.tabs.onUpdated.addListener(async (tabId, info, tab) => {
  if (info.status === "loading" || info.url) {
    await updateTabUI(tabId, tab.url);
  }
});

chrome.tabs.onActivated.addListener(async ({ tabId }) => {
  const tab = await chrome.tabs.get(tabId);
  await updateTabUI(tabId, tab.url);
});

chrome.action.onClicked.addListener(async (tab) => {
  const host = hostOf(tab.url);
  if (!host) return;
  const desktopHosts = await getDesktopHosts();
  if (desktopHosts.has(host)) {
    desktopHosts.delete(host);
  } else {
    desktopHosts.add(host);
  }
  await saveDesktopHosts(desktopHosts);
  await syncRules();
  await updateTabUI(tab.id, tab.url);
  await chrome.tabs.reload(tab.id, { bypassCache: true });
});

syncRules();
