import { type AppShellState, createAppShell } from "./AppShell";
import { checkForUpdates, handleRestartGuard } from "./about/aboutSession";
import { applyPwaUpdate } from "./about/applyUpdate";
import { loadDonations } from "./about/donations";
import { assetUrl } from "./assetUrl";
import { t } from "./i18n";
import { loadActiveModule, saveActiveModule } from "./settings/browsePrefs";
import { syncLanPoolOnStartup } from "./sync/startupSync";
import { importComposeSeedFeeds } from "./sync/seedImport";
import { loadLocalPool } from "./sync/lanPoolStorage";
import { loadLanClientPrefs } from "./sync/lanClientPrefs";
import { lanHubStart } from "./sync/lanHub";
import { initTheme, subscribeThemeChange } from "./theme";
import { refreshNewsArticles } from "./news/refreshNews";
import { refreshPodcastEpisodes } from "./podcasts/refreshPodcasts";

function isUpdateAvailableStatus(status: string): boolean {
  return status.startsWith(t("about.update.available"));
}

export function bootstrapApp(appRoot: HTMLDivElement): void {
  let state: AppShellState = {
    showAbout: false,
    showSettings: false,
    updateStatus: t("about.update.current"),
    donations: { enabled: false, message: "", links: [] },
    activeModule: loadActiveModule(),
  };

  async function handleApplyUpdate(): Promise<void> {
    if (!("serviceWorker" in navigator)) return;
    const registration = await navigator.serviceWorker.getRegistration();
    if (!registration) return;
    const applied = await applyPwaUpdate(registration);
    if (applied) {
      state = { ...state, updateStatus: t("about.update.restarting") };
      render();
    }
  }

  function render(): void {
    createAppShell(appRoot, state, {
      onState: (patch) => {
        if (patch.activeModule) saveActiveModule(patch.activeModule);
        state = { ...state, ...patch };
        render();
      },
      onUpdateCheckChange: (enabled) => {
        if (enabled) {
          void checkForUpdates().then((status) => {
            state = { ...state, updateStatus: status };
            render();
          });
        }
      },
      onApplyUpdate: () => {
        void handleApplyUpdate();
      },
      canApplyUpdate: isUpdateAvailableStatus(state.updateStatus),
    });
  }

  initTheme();
  subscribeThemeChange(() => render());
  render();

  // Auto-import Compose seed feeds when pool is empty (Desktop Tauri only)
  void (async () => {
    const pool = loadLocalPool();
    if (pool.subs.length === 0) {
      const imported = await importComposeSeedFeeds().catch(() => 0);
      if (imported > 0) {
        refreshNewsArticles().catch(() => {});
        refreshPodcastEpisodes().catch(() => {});
        render();
      }
    }
  })();

  // Auto-start LAN Hub if passphrase is set (Desktop Tauri only)
  void (async () => {
    const prefs = loadLanClientPrefs();
    if (prefs.passphrase.trim()) {
      lanHubStart(prefs.passphrase).catch(() => {});
    }
  })();

  void syncLanPoolOnStartup()
    .then((did) => {
      if (did) render();
    })
    .catch(() => {});
  void loadDonations().then((d) => {
    state = { ...state, donations: d };
    render();
  });

  if (!handleRestartGuard()) {
    void checkForUpdates().then((status) => {
      state = { ...state, updateStatus: status };
      render();
    });
  }

  window.addEventListener("online", render);
  window.addEventListener("offline", render);

  // Listen for Tauri "open-settings" event (from tray menu)
  if (typeof (window as any).__TAURI__ !== "undefined") {
    (window as any).__TAURI__.event?.listen("open-settings", () => {
      state = { ...state, showSettings: true, showAbout: false };
      render();
    });
  }

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register(assetUrl("sw.js")).catch(() => {});
    });
  }
}
