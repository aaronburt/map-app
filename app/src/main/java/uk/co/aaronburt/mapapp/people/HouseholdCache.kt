package uk.co.aaronburt.mapapp.people

import android.content.Context
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import uk.co.aaronburt.mapapp.home.Vault

class HouseholdCache(context: Context) {
    private val file = File(context.filesDir, "household")

    fun load(): Household? = try {
        if (file.exists()) Vault.open(file.readText())?.let(HouseholdJson::decode) else null
    } catch (_: IOException) {
        null
    }

    fun save(household: Household) {
        try {
            file.writeText(Vault.seal(HouseholdJson.encode(household)))
        } catch (_: IOException) {
            file.delete()
        } catch (_: GeneralSecurityException) {
            file.delete()
        }
    }

    fun clear() {
        file.delete()
    }
}
