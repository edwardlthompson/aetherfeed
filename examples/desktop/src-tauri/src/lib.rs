mod http_fetch;
mod lan_hub;
mod playback;
mod sync;

use std::net::{TcpListener, TcpStream};
use std::process;
use std::sync::atomic::{AtomicU32, Ordering};
use tauri::{AppHandle, Emitter, Manager};
use tauri::tray::TrayIconBuilder;

const SINGLE_INSTANCE_PORT: u16 = 18797;

/// Try to acquire a single-instance lock using a loopback TcpListener.
/// Returns true if we acquired the lock (we're the first instance).
fn try_acquire_lock() -> Option<TcpListener> {
    let addr = format!("127.0.0.1:{}", SINGLE_INSTANCE_PORT);
    match TcpListener::bind(&addr) {
        Ok(listener) => Some(listener),
        Err(_) => None, // Another instance is already listening
    }
}

/// Check if another instance is running by trying to connect to the lock port.
fn is_another_instance_running() -> bool {
    let addr = format!("127.0.0.1:{}", SINGLE_INSTANCE_PORT);
    TcpStream::connect(&addr).is_ok()
}

use http_fetch::http_get_text;
use lan_hub::{
    lan_hub_start, lan_hub_status, lan_hub_stop, lan_put_bearer, open_pool, seal_pool,
};
use playback::{
    playback_pause, playback_play, playback_position, playback_seek, playback_set_speed,
    playback_skip,
};
use sync::{sync_pull, sync_push};

static UNREAD_TOTAL: AtomicU32 = AtomicU32::new(0);
static LAN_HUB_RUNNING: AtomicU32 = AtomicU32::new(0);

fn tray_tooltip(count: u32, lan_running: bool) -> String {
    let hub_status = if lan_running { "LAN Hub: running on 8797" } else { "LAN Hub: stopped" };
    format!("AetherFeed — {count} unread | {hub_status}")
}

fn update_lan_hub_status(running: bool) {
    LAN_HUB_RUNNING.store(if running { 1 } else { 0 }, Ordering::Relaxed);
}

/// Taskbar/window title badge when count is non-zero (tray tooltip stays on [tray_tooltip]).
fn window_badge_title(count: u32) -> Option<String> {
    if count == 0 {
        None
    } else {
        Some(format!("AetherFeed ({count})"))
    }
}

fn apply_tray_tooltip(app: &AppHandle, count: u32) {
    if let Some(tray) = app.tray_by_id("main") {
        let lan_running = LAN_HUB_RUNNING.load(Ordering::Relaxed) == 1;
        let _ = tray.set_tooltip(Some(&tray_tooltip(count, lan_running)));
    }
}

/// Windows tray icons do not support numeric badges (`tray-icon` ignores `set_title` on Windows).
/// macOS may show a short title beside the icon. A true Windows taskbar overlay needs
/// `ITaskbarList3::SetOverlayIcon` against the main HWND — we mirror the count on the window
/// title when non-zero so the taskbar button still reflects unread load.
fn apply_tray_badge(app: &AppHandle, count: u32) {
    let badge = window_badge_title(count);
    if let Some(tray) = app.tray_by_id("main") {
        let _ = tray.set_title(badge.as_deref());
    }
    if let Some(window) = app.get_webview_window("main") {
        let title = badge.unwrap_or_else(|| "AetherFeed".to_string());
        let _ = window.set_title(&title);
    }
}

fn apply_unread_chrome(app: &AppHandle, count: u32) {
    let lan_running = LAN_HUB_RUNNING.load(Ordering::Relaxed) == 1;
    if let Some(tray) = app.tray_by_id("main") {
        let _ = tray.set_tooltip(Some(&tray_tooltip(count, lan_running)));
    }
    apply_tray_badge(app, count);
}

#[tauri::command]
fn unread_total() -> u32 {
    UNREAD_TOTAL.load(Ordering::Relaxed)
}

#[tauri::command]
fn set_unread_total(app: AppHandle, count: u32) -> u32 {
    UNREAD_TOTAL.store(count, Ordering::Relaxed);
    apply_unread_chrome(&app, count);
    
    // Update tray tooltip with new count
    if let Some(tray) = app.tray_by_id("main") {
        let lan_running = LAN_HUB_RUNNING.load(Ordering::Relaxed) == 1;
        let _ = tray.set_tooltip(Some(&tray_tooltip(count, lan_running)));
    }
    
    count
}

#[tauri::command]
fn app_data_dir(app: AppHandle) -> Result<String, String> {
    app.path()
        .app_data_dir()
        .map(|path| path.to_string_lossy().into_owned())
        .map_err(|err| err.to_string())
}

#[tauri::command]
fn import_compose_seed_feeds(app: AppHandle) -> Result<String, String> {
    let path = app.path()
        .app_data_dir()
        .map_err(|e| e.to_string())?
        .join("seed-library.json");
    
    if !path.exists() {
        return Ok("[]".to_string());
    }
    
    std::fs::read_to_string(&path)
        .map_err(|e| format!("Failed to read seed-library.json: {}", e))
}

pub fn run() {
    // Check for single-instance behavior using TcpListener
    if is_another_instance_running() {
        eprintln!("Another instance of AetherFeed is already running.");
        process::exit(1);
    }
    
    // Acquire the lock by binding to the port
    let _lock_listener = match try_acquire_lock() {
        Some(listener) => listener,
        None => {
            eprintln!("Another instance of AetherFeed is already running.");
            process::exit(1);
        }
    };
    
    tauri::Builder::default()
        .plugin(tauri_plugin_notification::init())
        .plugin(tauri_plugin_updater::Builder::new().build())
        .setup(|app| {
            let app_handle = app.handle();
            // Build system tray menu
            let show_menu_item = tauri::menu::MenuItemBuilder::with_id("show", "Show AetherFeed")
                .build(app_handle)?;
            let settings_menu_item = tauri::menu::MenuItemBuilder::with_id("settings", "Open LAN Hub Settings")
                .build(app_handle)?;
            let quit_menu_item = tauri::menu::MenuItemBuilder::with_id("quit", "Quit")
                .build(app_handle)?;
            
            let tray_menu = tauri::menu::MenuBuilder::new(app_handle)
                .item(&show_menu_item)
                .item(&settings_menu_item)
                .item(&quit_menu_item)
                .build()?;
            
            // Create tray icon with default app icon
            let _tray = TrayIconBuilder::new()
                .icon(app.default_window_icon().unwrap().clone())
                .menu(&tray_menu)
                .tooltip(&tray_tooltip(UNREAD_TOTAL.load(Ordering::Relaxed), false))
                .on_menu_event(move |app, event| {
                    match event.id().as_ref() {
                        "show" => {
                            if let Some(window) = app.get_webview_window("main") {
                                let _ = window.show();
                                let _ = window.set_focus();
                            }
                        }
                        "settings" => {
                            if let Some(window) = app.get_webview_window("main") {
                                let _ = window.show();
                                let _ = window.set_focus();
                                // Emit event to open settings panel
                                let _ = app.emit("open-settings", true);
                            }
                        }
                        "quit" => {
                            std::process::exit(0);
                        }
                        _ => {}
                    }
                })
                .build(app)
                .expect("Failed to build system tray");
            
            if let Some(window) = app.get_webview_window("main") {
                let _ = window.set_title("AetherFeed");
            }
            apply_unread_chrome(app.handle(), UNREAD_TOTAL.load(Ordering::Relaxed));
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            unread_total,
            set_unread_total,
            app_data_dir,
            import_compose_seed_feeds,
            playback_play,
            playback_pause,
            playback_seek,
            playback_skip,
            playback_set_speed,
            playback_position,
            sync_pull,
            sync_push,
            lan_hub_status,
            lan_hub_start,
            lan_hub_stop,
            seal_pool,
            open_pool,
            lan_put_bearer,
            http_get_text,
        ])
        .run(tauri::generate_context!())
        .expect("error while running AetherFeed");
}

#[cfg(test)]
mod tests {
    use super::{sync::SYNC_BLOB_NAME, tray_tooltip, window_badge_title};

    #[test]
    fn sync_blob_name_is_opaque_enc() {
        assert!(SYNC_BLOB_NAME.ends_with(".enc"));
    }

    #[test]
    fn tray_tooltip_matches_android_widget_contract() {
        assert_eq!(tray_tooltip(0, false), "AetherFeed — 0 unread | LAN Hub: stopped");
        assert_eq!(tray_tooltip(3, true), "AetherFeed — 3 unread | LAN Hub: running on 8797");
    }

    #[test]
    fn window_badge_title_only_when_nonzero() {
        assert_eq!(window_badge_title(0), None);
        assert_eq!(window_badge_title(5), Some("AetherFeed (5)".to_string()));
    }
}
