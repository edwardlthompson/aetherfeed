use std::collections::HashMap;
use std::sync::{Mutex, OnceLock};
use reqwest::blocking::Client;
use reqwest::header::{HeaderMap, AUTHORIZATION, CONTENT_TYPE};

pub const SYNC_BLOB_NAME: &str = "aetherfeed-sync.enc";

fn blob_store() -> &'static Mutex<HashMap<String, Vec<u8>>> {
    static STORE: OnceLock<Mutex<HashMap<String, Vec<u8>>>> = OnceLock::new();
    STORE.get_or_init(|| Mutex::new(HashMap::new()))
}

fn memory_key(endpoint: &str) -> String {
    format!("memory://{endpoint}")
}

fn is_memory_endpoint(endpoint: &str) -> bool {
    endpoint.starts_with("memory://") || endpoint.trim().is_empty()
}

fn basic_auth(user: &str, pass: &str) -> String {
    let auth = format!("{}:{}", user, pass);
    format!("Basic {}", base64::encode(auth))
}

pub fn webdav_pull(endpoint: String, user: Option<String>, pass: Option<String>) -> Result<Option<Vec<u8>>, String> {
    if is_memory_endpoint(&endpoint) {
        let key = memory_key(&endpoint);
        let guard = blob_store()
            .lock()
            .map_err(|_| "webdav store lock poisoned".to_string())?;
        return Ok(guard.get(&key).cloned());
    }

    let client = Client::new();
    let url = format!("{}/{}", endpoint.trim_end_matches('/'), SYNC_BLOB_NAME);
    
    let mut headers = HeaderMap::new();
    if let (Some(u), Some(p)) = (user, pass) {
        headers.insert(AUTHORIZATION, basic_auth(&u, &p).parse().unwrap());
    }

    let resp = client.get(url).headers(headers).send().map_err(|e| e.to_string())?;
    
    if resp.status() == 404 {
        return Ok(None);
    }
    if !resp.status().is_success() {
        return Err(format!("WebDAV pull HTTP {}", resp.status()));
    }
    
    Ok(Some(resp.bytes().map_err(|e| e.to_string())?.to_vec()))
}

pub fn webdav_push(endpoint: String, blob: Vec<u8>, user: Option<String>, pass: Option<String>) -> Result<(), String> {
    if blob.is_empty() {
        return Err("sync blob must not be empty".into());
    }
    if is_memory_endpoint(&endpoint) {
        let key = memory_key(&endpoint);
        let mut guard = blob_store()
            .lock()
            .map_err(|_| "webdav store lock poisoned".to_string())?;
        guard.insert(key, blob);
        return Ok(());
    }

    let client = Client::new();
    let url = format!("{}/{}", endpoint.trim_end_matches('/'), SYNC_BLOB_NAME);
    
    let mut headers = HeaderMap::new();
    if let (Some(u), Some(p)) = (user, pass) {
        headers.insert(AUTHORIZATION, basic_auth(&u, &p).parse().unwrap());
    }
    headers.insert(CONTENT_TYPE, "application/octet-stream".parse().unwrap());

    let resp = client.put(url).headers(headers).body(blob).send().map_err(|e| e.to_string())?;
    
    if !resp.status().is_success() {
        return Err(format!("WebDAV push HTTP {}", resp.status()));
    }
    
    Ok(())
}

#[tauri::command]
pub fn sync_pull(endpoint: String, user: Option<String>, pass: Option<String>) -> Result<Option<Vec<u8>>, String> {
    webdav_pull(endpoint, user, pass)
}

#[tauri::command]
pub fn sync_push(endpoint: String, blob: Vec<u8>, user: Option<String>, pass: Option<String>) -> Result<(), String> {
    webdav_push(endpoint, blob, user, pass)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn push_then_pull_round_trip_in_memory() {
        let endpoint = "memory://dav.example.test/sync".to_string();
        assert!(webdav_pull(endpoint.clone(), None, None).unwrap().is_none());
        let blob = vec![1u8, 2, 3];
        webdav_push(endpoint.clone(), blob.clone(), None, None).unwrap();
        assert_eq!(webdav_pull(endpoint, None, None).unwrap(), Some(blob));
    }
}
