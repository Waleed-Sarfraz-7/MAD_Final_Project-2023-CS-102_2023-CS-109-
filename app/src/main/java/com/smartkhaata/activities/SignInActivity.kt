package com.smartkhaata.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.smartkhaata.R
import com.smartkhaata.databinding.ActivitySignInBinding
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.utils.SharedPrefHelper
import kotlinx.coroutines.launch

class SignInActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignInBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            account?.idToken?.let { firebaseAuthWithGoogle(it) }
                ?: showError("Google Sign-In failed: no ID token")
        } catch (e: ApiException) {
            showError("Google Sign-In failed: ${e.localizedMessage}")
            setLoading(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignInBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Check if user is already signed in
        val role = SharedPrefHelper.getUserRole(this)
        val isWorker = role == "worker"
        val loggedInWorkerId = SharedPrefHelper.getLoggedInWorkerId(this)
        
        if ((auth.currentUser != null && !isWorker) || (isWorker && loggedInWorkerId != null)) {
            navigateToMain()
            return
        }

        setupGoogleSignIn()
        setupAnimations()
        setupListeners()
    }

    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private fun setupAnimations() {
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        val slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up)

        binding.ivLogo.startAnimation(fadeIn)
        binding.tvAppName.startAnimation(fadeIn)
        binding.cardContainer.startAnimation(slideUp)
    }

    private fun setupListeners() {
        binding.btnSignIn.setOnClickListener {
            val identifier = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (identifier.isEmpty() || password.isEmpty()) {
                showError("Please enter your credentials")
                return@setOnClickListener
            }
            
            performSignIn(identifier, password)
        }

        binding.btnGoogleSignIn.setOnClickListener {
            signInWithGoogle()
        }

        binding.tvSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        binding.tvForgotPassword.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Enter a valid email address to reset password")
                return@setOnClickListener
            }
            setLoading(true)
            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    setLoading(false)
                    if (task.isSuccessful) {
                        hideError()
                        Toast.makeText(this, "Password reset email sent", Toast.LENGTH_LONG).show()
                    } else {
                        showError(task.exception?.localizedMessage ?: "Failed to send reset email")
                    }
                }
        }
    }

    private fun performSignIn(identifier: String, password: String) {
        setLoading(true)
        hideError()

        lifecycleScope.launch {
            val db = AppDatabase.getInstance(this@SignInActivity)
            val workerDao = db.workerDao()

            // 1. Try Worker Login (Local DB)
            val isEmail = android.util.Patterns.EMAIL_ADDRESS.matcher(identifier).matches()
            val worker = if (isEmail) {
                workerDao.getWorkerByEmail(identifier)
            } else {
                workerDao.getWorkerByUsername(identifier)
            }

            if (worker != null && worker.password == password) {
                // Worker login successful
                SharedPrefHelper.setUserRole(this@SignInActivity, "worker")
                SharedPrefHelper.setLoggedInWorkerId(this@SignInActivity, worker.id)
                SharedPrefHelper.setLoggedInWorkerName(this@SignInActivity, worker.name)
                SharedPrefHelper.setLoggedInWorkerUsername(this@SignInActivity, worker.username)
                navigateToMain()
            } else {
                // 2. Try Owner Login (Firebase)
                if (isEmail) {
                    auth.signInWithEmailAndPassword(identifier, password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                SharedPrefHelper.setUserRole(this@SignInActivity, "owner")
                                SharedPrefHelper.clearWorkerSession(this@SignInActivity)
                                navigateToMain()
                            } else {
                                setLoading(false)
                                showError(task.exception?.localizedMessage ?: "Invalid credentials")
                            }
                        }
                } else {
                    setLoading(false)
                    showError("Invalid username or password")
                }
            }
        }
    }

    private fun signInWithGoogle() {
        setLoading(true)
        hideError()
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    SharedPrefHelper.setUserRole(this, "owner")
                    SharedPrefHelper.clearWorkerSession(this)
                    
                    auth.currentUser?.displayName?.let { name ->
                        if (name.isNotEmpty()) {
                            val prefs = getSharedPreferences("SmartKhaataPrefs", MODE_PRIVATE)
                            if (prefs.getString("business_name", null) == null) {
                                prefs.edit().putString("business_name", "$name's Business").apply()
                            }
                        }
                    }
                    navigateToMain()
                } else {
                    setLoading(false)
                    showError(task.exception?.localizedMessage ?: "Authentication failed")
                }
            }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        finish()
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        binding.tvError.visibility = View.GONE
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSignIn.isEnabled = !loading
        binding.btnGoogleSignIn.isClickable = !loading
        binding.btnSignIn.alpha = if (loading) 0.6f else 1.0f
        binding.btnGoogleSignIn.alpha = if (loading) 0.6f else 1.0f
    }
}
