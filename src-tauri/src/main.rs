#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use tauri::{Url, WebviewUrl, WebviewWindowBuilder};

/// Runs in every frame before the page scripts (see shield.js).
const SHIELD: &str = include_str!("../shield.js");

/// The app's own pages are served from these hosts; everything else is external.
fn is_app(url: &Url) -> bool {
    url.scheme() == "tauri" || matches!(url.host_str(), Some("tauri.localhost") | Some("localhost"))
}

/// Top-level navigation to another site leaves the app: open it in the default browser instead.
fn open_in_browser(url: &str) {
    let _ = std::process::Command::new("explorer").arg(url).spawn();
}

fn main() {
    tauri::Builder::default()
        .setup(|app| {
            WebviewWindowBuilder::new(app, "main", WebviewUrl::App("index.html".into()))
                .title("X-Lunar")
                .inner_size(1200.0, 800.0)
                .min_inner_size(380.0, 600.0)
                .background_color(tauri::window::Color(0, 0, 0, 255))
                .initialization_script(SHIELD)
                .on_navigation(|url| {
                    if is_app(url) {
                        return true;
                    }
                    if matches!(url.scheme(), "http" | "https") {
                        open_in_browser(url.as_str());
                    }
                    false
                })
                .build()?;
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("error while running X-Lunar");
}
