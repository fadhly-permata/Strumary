package fp.strumary.data.remote

import android.content.Context
import android.content.SharedPreferences

class SupabaseCredentialManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("strumary_credentials", Context.MODE_PRIVATE)

    var supabaseUrl: String
        get() = prefs.getString("supabase_url", "") ?: ""
        set(value) = prefs.edit().putString("supabase_url", value).apply()

    var supabaseAnonKey: String
        get() = prefs.getString("supabase_anon_key", "") ?: ""
        set(value) = prefs.edit().putString("supabase_anon_key", value).apply()

    var githubPAT: String
        get() = prefs.getString("github_pat", "") ?: ""
        set(value) = prefs.edit().putString("github_pat", value).apply()

    var defaultGistId: String
        get() = prefs.getString("default_gist_id", "") ?: ""
        set(value) = prefs.edit().putString("default_gist_id", value).apply()

    val isConfigured: Boolean
        get() = githubPAT.isNotBlank() || (supabaseUrl.isNotBlank() && supabaseAnonKey.isNotBlank())
}
