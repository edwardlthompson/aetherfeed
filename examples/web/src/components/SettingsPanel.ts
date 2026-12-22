import { t } from "../i18n";
import {
  applySettingsThemeMode,
  getSettingsThemeMode,
  isUpdateCheckEnabled,
  setUpdateCheckEnabled,
} from "../settings/preferences";
import { appendReaderSettings } from "../settings/readerSettingsUi";
import {
  LAN_CLIENT_PASS_KEY,
  LAN_CLIENT_URL_KEY,
  saveLanClientPrefs,
} from "../sync/lanClientPrefs";
import { type LanHubStatus, lanHubStart, lanHubStatus, lanHubStop } from "../sync/lanHub";
import { syncLanPool } from "../sync/lanPoolClient";
import { importComposeSeedFeeds } from "../sync/seedImport";
import { refreshNewsArticles } from "../news/refreshNews";
import { refreshPodcastEpisodes } from "../podcasts/refreshPodcasts";
import type { ThemeMode } from "../theme";
import QRCode from "qrcode";
import {
  generatePassphrase,
  buildPairUri,
  pickLanUrl,
} from "../sync/pairUri";

export type SettingsPanelCallbacks = {
  onClose: () => void;
  onUpdateCheckChange?: (enabled: boolean) => void;
};

export function createSettingsPanel(callbacks: SettingsPanelCallbacks): HTMLElement {
  const panel = document.createElement("section");
  panel.className = "af-settings-panel";
  panel.setAttribute("aria-label", t("settings.title"));
  panel.dataset.testid = "settings-panel";

  const themeMode = getSettingsThemeMode();
  const updateEnabled = isUpdateCheckEnabled();
  const savedUrl = localStorage.getItem(LAN_CLIENT_URL_KEY) || "http://127.0.0.1:8797";
  const savedPass = localStorage.getItem(LAN_CLIENT_PASS_KEY) || "";

  panel.innerHTML = `
    <header class="af-settings-header">
      <h2>${t("settings.title")}</h2>
      <button type="button" class="af-settings-close" aria-label="${t("settings.close")}">×</button>
    </header>
    <label class="af-settings-field">
      <span>${t("settings.theme.label")}</span>
      <select data-settings-theme>
        <option value="system">${t("settings.theme.mode.system")}</option>
        <option value="light">${t("settings.theme.mode.light")}</option>
        <option value="dark">${t("settings.theme.mode.dark")}</option>
      </select>
    </label>
    <label class="af-settings-field gp-settings-toggle">
      <input type="checkbox" data-settings-update ${updateEnabled ? "checked" : ""} />
      <span>${t("settings.update_check.label")}</span>
    </label>
    <div class="af-settings-field" data-lan-hub>
      <strong>${t("settings.lan_hub.title")}</strong>
      <p class="af-settings-hint">${t("settings.lan_hub.hint")}</p>
      <label>
        <span>${t("settings.lan_hub.passphrase")}</span>
        <div style="display:flex;gap:0.5ch">
          <input type="password" data-lan-passphrase autocomplete="off" value="${savedPass.replace(/"/g, "&quot;")}" />
          <button type="button" data-lan-toggle-pass aria-label="Show/hide passphrase">👁</button>
        </div>
      </label>
      <div class="af-settings-actions">
        <button type="button" data-lan-start>${t("settings.lan_hub.start")}</button>
        <button type="button" data-lan-stop>${t("settings.lan_hub.stop")}</button>
      </div>
      <p data-lan-urls aria-live="polite">${t("settings.lan_hub.urls")}: —</p>
      <div style="display:flex;gap:0.5ch;align-items:center">
        <button type="button" data-lan-copy-urls aria-label="Copy LAN Hub URLs">📋 Copy URLs</button>
      </div>
      <p class="af-settings-hint">${t("settings.lan_hub.client_hint")}</p>
      <label>
        <span>${t("settings.lan_hub.client_url")}</span>
        <input type="url" data-lan-client-url value="${savedUrl.replace(/"/g, "&quot;")}" placeholder="http://127.0.0.1:8797" />
      </label>
      <button type="button" data-lan-sync>${t("settings.lan_hub.sync")}</button>
      <button type="button" data-import-seed>Import Desktop Feeds</button>
      <div class="af-settings-field">
        <strong>Quick Pair (QR Code)</strong>
        <p class="af-settings-hint">Scan with Android app to pair instantly</p>
        <div style="display:flex;gap:0.5ch;flex-wrap:wrap">
          <button type="button" data-lan-quick-pair>📷 Quick Pair (QR Code)</button>
          <button type="button" data-lan-copy-pair>📋 Copy Pairing Link</button>
          <button type="button" data-lan-rotate>🔄 Rotate Secret</button>
        </div>
        <div id="lan-qr-container" style="margin-top:0.5em;display:none">
          <img data-lan-qr alt="LAN pairing QR code" style="max-width:220px;width:100%" />
        </div>
      </div>
      <p data-lan-status aria-live="polite"></p>
    </div>
  `;

  const themeSelect = panel.querySelector<HTMLSelectElement>("[data-settings-theme]");
  if (themeSelect) {
    themeSelect.value = themeMode;
    themeSelect.addEventListener("change", () => {
      applySettingsThemeMode(themeSelect.value as ThemeMode);
    });
  }

  panel
    .querySelector<HTMLInputElement>("[data-settings-update]")
    ?.addEventListener("change", (e) => {
      const checked = (e.target as HTMLInputElement).checked;
      setUpdateCheckEnabled(checked);
      callbacks.onUpdateCheckChange?.(checked);
    });

  const urlsEl = panel.querySelector<HTMLElement>("[data-lan-urls]");
  const statusEl = panel.querySelector<HTMLElement>("[data-lan-status]");
  const passEl = panel.querySelector<HTMLInputElement>("[data-lan-passphrase]");
  const clientUrlEl = panel.querySelector<HTMLInputElement>("[data-lan-client-url]");
  const togglePassBtn = panel.querySelector<HTMLButtonElement>("[data-lan-toggle-pass]");
  const copyUrlsBtn = panel.querySelector<HTMLButtonElement>("[data-lan-copy-urls]");

  // Show/Hide passphrase toggle
  if (togglePassBtn && passEl) {
    togglePassBtn.addEventListener("click", () => {
      passEl.type = passEl.type === "password" ? "text" : "password";
      togglePassBtn.textContent = passEl.type === "password" ? "👁" : "🙈";
    });
  }

  // Copy URLs button
  if (copyUrlsBtn && urlsEl) {
    copyUrlsBtn.addEventListener("click", async () => {
      const text = urlsEl.textContent || "";
      if (text.includes(":") && !text.endsWith("—")) {
        try {
          await navigator.clipboard.writeText(text.replace(/.*?:\s*/, ""));
          copyUrlsBtn.textContent = "✓ Copied!";
          setTimeout(() => { copyUrlsBtn.textContent = "📋 Copy URLs"; }, 1500);
        } catch {
          copyUrlsBtn.textContent = "✗ Failed";
          setTimeout(() => { copyUrlsBtn.textContent = "📋 Copy URLs"; }, 1500);
        }
      }
    });
  }

  const renderHub = (status: LanHubStatus | null) => {
    if (!urlsEl || !statusEl) return;
    if (!status) {
      return;
    }
    urlsEl.textContent = `${t("settings.lan_hub.urls")}: ${status.lanUrls.join(" · ") || "—"}`;
    if (status.running && clientUrlEl && !clientUrlEl.value.trim()) {
      clientUrlEl.value =
        status.lanUrls.find((u) => u.includes("127.0.0.1")) || status.lanUrls[0] || "";
    }
    statusEl.textContent = status.running
      ? `Hub running on port ${status.port} (etag ${status.etag})`
      : statusEl.textContent || "Hub stopped";
  };

  void lanHubStatus()
    .then(renderHub)
    .catch(() => renderHub(null));

  panel.querySelector("[data-lan-start]")?.addEventListener("click", () => {
    const passphrase = passEl?.value ?? "";
    saveLanClientPrefs(clientUrlEl?.value ?? "", passphrase);
    void lanHubStart(passphrase)
      .then((status) => {
        renderHub(status);
        if (clientUrlEl && status.lanUrls.length) {
          clientUrlEl.value =
            status.lanUrls.find((u) => u.includes("127.0.0.1")) || status.lanUrls[0];
          saveLanClientPrefs(clientUrlEl.value, passphrase);
        }
      })
      .catch((err: unknown) => {
        if (statusEl) statusEl.textContent = String(err);
      });
  });

  panel.querySelector("[data-lan-stop]")?.addEventListener("click", () => {
    void lanHubStop()
      .then(renderHub)
      .catch((err: unknown) => {
        if (statusEl) statusEl.textContent = String(err);
      });
  });

  panel.querySelector("[data-lan-sync]")?.addEventListener("click", () => {
    const passphrase = passEl?.value ?? "";
    const hubUrl = clientUrlEl?.value ?? "";
    saveLanClientPrefs(hubUrl, passphrase);
    void syncLanPool(hubUrl, passphrase)
      .then((doc) => {
        if (statusEl) {
          statusEl.textContent = `Synced (${doc.subs.length} feeds) — use the same URL/pass on phone & tablet`;
        }
        // Refresh RSS articles and podcasts after sync (fail-soft)
        refreshNewsArticles().catch(() => {});
        refreshPodcastEpisodes().catch(() => {});
      })
      .catch((err: unknown) => {
        if (statusEl) statusEl.textContent = String(err);
      });
  });

  panel.querySelector("[data-import-seed]")?.addEventListener("click", async () => {
    const n = await importComposeSeedFeeds();
    if (statusEl) {
      statusEl.textContent = `Imported ${n} desktop feeds`;
    }
    refreshNewsArticles().catch(() => {});
    refreshPodcastEpisodes().catch(() => {});
  });

  const qrContainer = panel.querySelector<HTMLElement>("#lan-qr-container");
  const qrImg = panel.querySelector<HTMLImageElement>("[data-lan-qr]");

  // Quick Pair (QR Code) button
  panel.querySelector("[data-lan-quick-pair]")?.addEventListener("click", async () => {
    let passphrase = passEl?.value ?? "";
    if (!passphrase.trim()) {
      passphrase = generatePassphrase();
      if (passEl) passEl.value = passphrase;
    }

    saveLanClientPrefs(clientUrlEl?.value ?? "", passphrase);

    try {
      const status = await lanHubStart(passphrase);
      renderHub(status);
      if (status.lanUrls.length && clientUrlEl && !clientUrlEl.value.trim()) {
        clientUrlEl.value = pickLanUrl(status.lanUrls);
        saveLanClientPrefs(clientUrlEl.value, passphrase);
      }

      const hubUrl = pickLanUrl(status.lanUrls);
      const pairUri = buildPairUri(hubUrl, passphrase);

      if (qrImg && qrContainer) {
        qrContainer.style.display = "block";
        const dataUrl = await QRCode.toDataURL(pairUri, { width: 220, margin: 2 });
        qrImg.src = dataUrl;
      }
    } catch (err: unknown) {
      if (statusEl) statusEl.textContent = String(err);
    }
  });

  // Copy Pairing Link button
  panel.querySelector("[data-lan-copy-pair]")?.addEventListener("click", async () => {
    const passphrase = passEl?.value ?? "";
    if (!passphrase.trim()) {
      if (statusEl) statusEl.textContent = "Enter a passphrase first";
      return;
    }

    try {
      const status = await lanHubStatus();
      if (!status?.running || !status.lanUrls.length) {
        if (statusEl) statusEl.textContent = "Start the LAN Hub first";
        return;
      }

      const hubUrl = pickLanUrl(status.lanUrls);
      const pairUri = buildPairUri(hubUrl, passphrase);

      await navigator.clipboard.writeText(pairUri);
      if (statusEl) {
        statusEl.textContent = "Pairing link copied to clipboard";
        setTimeout(() => { statusEl.textContent = ""; }, 2000);
      }
    } catch (err: unknown) {
      if (statusEl) statusEl.textContent = String(err);
    }
  });

  // Rotate Secret button
  panel.querySelector("[data-lan-rotate]")?.addEventListener("click", async () => {
    const newPassphrase = generatePassphrase();
    if (passEl) passEl.value = newPassphrase;

    try {
      await lanHubStop();
      renderHub(null);
      await lanHubStart(newPassphrase);
      saveLanClientPrefs(clientUrlEl?.value ?? "", newPassphrase);
      if (statusEl) {
        statusEl.textContent = "Secret rotated — old devices revoked";
        setTimeout(() => { statusEl.textContent = ""; }, 3000);
      }
    } catch (err: unknown) {
      if (statusEl) statusEl.textContent = String(err);
    }
  });

  appendReaderSettings(panel);
  panel.querySelector(".af-settings-close")?.addEventListener("click", callbacks.onClose);
  return panel;
}
