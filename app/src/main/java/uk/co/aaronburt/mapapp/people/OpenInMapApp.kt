package uk.co.aaronburt.mapapp.people

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import uk.co.aaronburt.mapapp.R

fun openInMapApp(context: Context, person: Person) {
    fun say(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    val location = person.location ?: return say(context.getString(R.string.no_location, person.name))
    val view = Intent(Intent.ACTION_VIEW, geoLink(location, person.name).toUri())
    if (view.resolveActivity(context.packageManager) == null) return say(context.getString(R.string.no_map_app))
    context.startActivity(Intent.createChooser(view, null))
}
