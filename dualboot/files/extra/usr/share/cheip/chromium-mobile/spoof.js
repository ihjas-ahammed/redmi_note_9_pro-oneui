(() => {
  const MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Redmi Note 9 Pro Max) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36";

  // Keep navigator.userAgent / userAgentData aligned with the active HTTP header
  // mode (only apply mobile overrides when server didn't see Desktop mode via
  // chrome.storage — read synchronously via our flag stamped by background.js?
  // Simpler: match viewport/touch on default mobile launches; sites checking
  // Sec-CH-UA-Mobile / User-Agent HTTP headers already switch immediately).
  const define = (obj, prop, value) => {
    try {
      Object.defineProperty(obj, prop, { get: () => value, configurable: true });
    } catch {}
  };

  if (navigator.maxTouchPoints < 5) {
    define(navigator, "maxTouchPoints", 5);
  }
  if (window.innerWidth > 0 && window.innerWidth <= 560) {
    define(navigator, "userAgent", MOBILE_UA);
    define(navigator, "platform", "Linux armv8l");
    if (navigator.userAgentData) {
      define(navigator.userAgentData, "mobile", true);
      define(navigator.userAgentData, "platform", "Android");
    }
  }
})();
