package com.smartkhaata.activities

import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.android.material.navigation.NavigationView
import com.smartkhaata.R
import com.smartkhaata.databinding.ActivityMainBinding
import com.smartkhaata.fragments.*
import com.smartkhaata.receivers.NetworkReceiver
import com.smartkhaata.utils.SharedPrefHelper

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var toggle: ActionBarDrawerToggle
    private val networkReceiver = NetworkReceiver()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Auth check for both owner (Firebase) and worker (Local session)
        val role = SharedPrefHelper.getUserRole(this)
        val isWorker = role == "worker"
        val isWorkerLoggedIn = isWorker && SharedPrefHelper.getLoggedInWorkerId(this) != null

        if (FirebaseAuth.getInstance().currentUser == null && !isWorkerLoggedIn) {
            startActivity(Intent(this, SignInActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        toggle = ActionBarDrawerToggle(this, binding.drawerLayout, binding.toolbar,
            R.string.navigation_drawer_open, R.string.navigation_drawer_close)
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        binding.navView.setNavigationItemSelectedListener(this)

        // Configure drawer items visibility based on user role
        val menu = binding.navView.menu
        menu.findItem(R.id.nav_workers)?.isVisible = !isWorker
        menu.findItem(R.id.nav_approvals)?.isVisible = !isWorker
        menu.findItem(R.id.nav_reports)?.isVisible = !isWorker
        menu.findItem(R.id.nav_settings)?.isVisible = !isWorker

        updateDrawerHeader()

        if (savedInstanceState == null) {
            loadFragment(HomeFragment(), "Dashboard")
            binding.navView.setCheckedItem(R.id.nav_home)
        }

        @Suppress("DEPRECATION")
        registerReceiver(networkReceiver, IntentFilter("android.net.conn.CONNECTIVITY_CHANGE"))
        
        checkNotificationPermission()
    }

    private fun checkNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) 
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    fun loadFragment(fragment: Fragment, title: String, isInitialLoad: Boolean = false) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
        
        if (!isInitialLoad) {
            transaction.addToBackStack(null)
        }
        
        transaction.commit()
        supportActionBar?.title = title
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        
        // Update selected item in navigation view
        when (fragment) {
            is HomeFragment -> binding.navView.setCheckedItem(R.id.nav_home)
            is SalesFragment -> binding.navView.setCheckedItem(R.id.nav_sales)
            is CustomerFragment -> binding.navView.setCheckedItem(R.id.nav_customers)
            is SupplierFragment -> binding.navView.setCheckedItem(R.id.nav_suppliers)
            is ProductFragment -> binding.navView.setCheckedItem(R.id.nav_products)
            is TransactionFragment -> binding.navView.setCheckedItem(R.id.nav_transactions)
            is ReportFragment -> binding.navView.setCheckedItem(R.id.nav_reports)
            is WorkerFragment -> binding.navView.setCheckedItem(R.id.nav_workers)
            is ApprovalsFragment -> binding.navView.setCheckedItem(R.id.nav_approvals)
            is SettingsFragment -> binding.navView.setCheckedItem(R.id.nav_settings)
        }
    }

    private fun updateDrawerHeader() {
        val header = binding.navView.getHeaderView(0)
        val businessNameTv = header?.findViewById<TextView>(R.id.tv_business_name)
        val subtitleTv = header?.findViewById<TextView>(R.id.tv_drawer_subtitle)

        val role = SharedPrefHelper.getUserRole(this)
        val businessName = SharedPrefHelper.getBusinessName(this)
        if (role == "worker") {
            val workerName = SharedPrefHelper.getLoggedInWorkerName(this) ?: "Worker"
            businessNameTv?.text = businessName
            subtitleTv?.text = "Worker: $workerName"
        } else {
            businessNameTv?.text = businessName
            subtitleTv?.text = "Owner Mode"
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_home         -> loadFragment(HomeFragment(),        "Dashboard")
            R.id.nav_sales        -> loadFragment(SalesFragment(),       "Daily Sales")
            R.id.nav_customers    -> loadFragment(CustomerFragment(),    "Customers")
            R.id.nav_suppliers    -> loadFragment(SupplierFragment(),    "Suppliers")
            R.id.nav_products     -> loadFragment(ProductFragment(),     "Products")
            R.id.nav_transactions -> loadFragment(TransactionFragment(), "Transactions")
            R.id.nav_reports      -> loadFragment(ReportFragment(),      "Reports")
            R.id.nav_workers      -> loadFragment(WorkerFragment(),      "Manage Workers")
            R.id.nav_approvals    -> loadFragment(ApprovalsFragment(),    "Pending Approvals")
            R.id.nav_settings     -> loadFragment(SettingsFragment(),    "Settings")
            R.id.nav_logout       -> logoutUser()
        }
        return true
    }

    private fun logoutUser() {
        val role = SharedPrefHelper.getUserRole(this)
        if (role == "worker") {
            SharedPrefHelper.clearWorkerSession(this)
            SharedPrefHelper.setUserRole(this, "owner")
            
            startActivity(Intent(this, SignInActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            finish()
        } else {
            FirebaseAuth.getInstance().signOut()
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
            GoogleSignIn.getClient(this, gso).signOut().addOnCompleteListener {
                startActivity(Intent(this, SignInActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                finish()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START))
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        else @Suppress("DEPRECATION") super.onBackPressed()
    }

    override fun onResume() { super.onResume(); updateDrawerHeader() }
    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(networkReceiver) } catch (_: Exception) {}
    }
}
