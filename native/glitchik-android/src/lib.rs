use glitchik_core::{ListeningHistory, PlaylistLibrary, PlayedTrack};
use jni::objects::{JClass, JString};
use jni::sys::{jint, jstring};
use jni::JNIEnv;

fn read_string(env: &mut JNIEnv<'_>, value: JString<'_>) -> Result<String, ()> {
    env.get_string(&value).map(Into::into).map_err(|_| ())
}

fn write_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value)
        .map(|result| result.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_glitchik_app_nativebridge_GlitchikNative_nativeRecordHistory(
    mut env: JNIEnv<'_>, _class: JClass<'_>,
    history_json: JString<'_>, track_json: JString<'_>,
) -> jstring {
    let raw_history = read_string(&mut env, history_json).unwrap_or_else(|_| "[]".to_owned());
    let mut history = ListeningHistory::from_json_or_empty(&raw_history);
    let changed = read_string(&mut env, track_json).ok()
        .and_then(|raw| serde_json::from_str::<PlayedTrack>(&raw).ok())
        .map(|track| history.record(track))
        .unwrap_or(false);
    let response = serde_json::json!({
        "changed": changed,
        "history": history.to_json(),
    }).to_string();
    write_string(&mut env, response)
}

#[no_mangle]
pub extern "system" fn Java_com_glitchik_app_nativebridge_GlitchikNative_nativeNormalizePlaylists(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    playlists_json: JString<'_>,
) -> jstring {
    let raw = read_string(&mut env, playlists_json).unwrap_or_else(|_| "[]".to_owned());
    let playlists = PlaylistLibrary::from_json_or_empty(&raw);
    write_string(&mut env, playlists.to_json())
}

#[no_mangle]
pub extern "system" fn Java_com_glitchik_app_nativebridge_GlitchikNative_nativeRecentHistory(
    mut env: JNIEnv<'_>, _class: JClass<'_>,
    history_json: JString<'_>, limit: jint,
) -> jstring {
    let raw_history = read_string(&mut env, history_json).unwrap_or_else(|_| "[]".to_owned());
    let history = ListeningHistory::from_json_or_empty(&raw_history);
    let response = serde_json::to_string(&history.recent(limit.max(1) as usize))
        .unwrap_or_else(|_| "[]".to_owned());
    write_string(&mut env, response)
}
