package com.brospace.app

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

data class ClonedApp(
    val id: String,
    val appName: String,
    val packageName: String,
    val cloneNumber: Int
) {
    override fun toString(): String = "$appName (Clone #$cloneNumber)"
}

class MainActivity : AppCompatActivity() {

    private val clonedList = mutableListOf<ClonedApp>()
    private lateinit var adapter: ArrayAdapter<ClonedApp>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnAddClone: Button = findViewById(R.id.btnAddClone)
        val listClonedApps: ListView = findViewById(R.id.listClonedApps)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, clonedList)
        listClonedApps.adapter = adapter

        btnAddClone.setOnClickListener {
            showInstalledAppsDialog()
        }

        listClonedApps.setOnItemClickListener { _, _, position, _ ->
            val selectedClone = clonedList[position]
            showCloneOptionsDialog(selectedClone, position)
        }
    }

    private fun showInstalledAppsDialog() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .sortedBy { pm.getApplicationLabel(it).toString() }

        val appNames = apps.map { pm.getApplicationLabel(it).toString() }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Bro Space - অ্যাপ বেছে নিন")
            .setItems(appNames) { _, which ->
                val targetApp = apps[which]
                val appName = pm.getApplicationLabel(targetApp).toString()
                val existingCount = clonedList.count { it.packageName == targetApp.packageName }
                val newClone = ClonedApp(
                    id = "${targetApp.packageName}_${existingCount + 1}",
                    appName = appName,
                    packageName = targetApp.packageName,
                    cloneNumber = existingCount + 1
                )
                clonedList.add(newClone)
                adapter.notifyDataSetChanged()
                Toast.makeText(this, "$appName (Clone #${newClone.cloneNumber}) তৈরি হয়েছে!", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showCloneOptionsDialog(clone: ClonedApp, position: Int) {
        val options = arrayOf("অ্যাপ ওপেন করুন", "হোম স্ক্রিনে শর্টকাট দিন", "ক্লোন ডিলিট করুন")

        AlertDialog.Builder(this)
            .setTitle(clone.toString())
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openClonedApp(clone)
                    1 -> createHomeScreenShortcut(clone)
                    2 -> {
                        clonedList.removeAt(position)
                        adapter.notifyDataSetChanged()
                        Toast.makeText(this, "ক্লোন ডিলিট করা হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun openClonedApp(clone: ClonedApp) {
        val launchIntent = packageManager.getLaunchIntentForPackage(clone.packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "অ্যাপটি ওপেন করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createHomeScreenShortcut(clone: ClonedApp) {
        if (ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
            val shortcutIntent = Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra("CLONE_ID", clone.id)
            }

            val pinShortcutInfo = ShortcutInfoCompat.Builder(this, clone.id)
                .setShortLabel("${clone.appName} #${clone.cloneNumber}")
                .setIcon(IconCompat.createWithResource(this, android.R.mipmap.sym_def_app_icon))
                .setIntent(shortcutIntent)
                .build()

            ShortcutManagerCompat.requestPinShortcut(this, pinShortcutInfo, null)
            Toast.makeText(this, "হোম স্ক্রিনে শর্টকাট পাঠানো হচ্ছে...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "আপনার লঞ্চার শর্টকাট সাপোর্ট করে না", Toast.LENGTH_SHORT).show()
        }
    }
}
