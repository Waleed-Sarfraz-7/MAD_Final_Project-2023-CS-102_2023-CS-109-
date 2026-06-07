package com.smartkhaata.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.smartkhaata.R
import com.smartkhaata.databinding.ActivitySignUpBinding

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            account?.idToken?.let { firebaseAuthWithGoogle(it) }
                ?: showError("Google Sign-Up failed: no ID token")
        } catch (e: ApiException) {
            showError("Google Sign-Up failed: ${e.localizedMessage}")
            setLoading(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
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
        binding.btnSignUp.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()

            if (validateInput(name, email, password, confirmPassword)) {
                signUpWithEmail(name, email, password)
            }
        }

        binding.btnGoogleSignUp.setOnClickListener {
            signUpWithGoogle()
        }

        binding.tvSignIn.setOnClickListener {
            finish()
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
    }

    private fun validateInput(
        name: String, email: String,
        password: String, confirmPassword: String
    ): Boolean {
        if (name.isEmpty()) {
            showError("Please enter your name")
            return false
        }
        if (email.isEmpty()) {
            showError("Please enter your email")
            return false
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Please enter a valid email")
            return false
        }
        if (password.isEmpty()) {
            showError("Please enter a password")
            return false
        }
        if (password.length < 6) {
            showError("Password must be at least 6 characters")
            return false
        }
        if (password != confirmPassword) {
            showError("Passwords do not match")
            return false
        }
        return true
    }

    private fun signUpWithEmail(name: String, email: String, password: String) {
        setLoading(true)
        hideError()

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Update user profile with display name
                    val user = auth.currentUser
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()

                    user?.updateProfile(profileUpdates)?.addOnCompleteListener { profileTask ->
                        if (profileTask.isSuccessful) {
                            // Set business name
                            val prefs = getSharedPreferences("SmartKhaataPrefs", MODE_PRIVATE)
                            prefs.edit().putString("business_name", "$name's Business").apply()
                        }
                        navigateToMain()
                    } ?: navigateToMain()
                } else {
                    setLoading(false)
                    showError(task.exception?.localizedMessage ?: "Sign up failed")
                }
            }
    }

    private fun signUpWithGoogle() {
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
        binding.btnSignUp.isEnabled = !loading
        binding.btnGoogleSignUp.isClickable = !loading
        binding.btnSignUp.alpha = if (loading) 0.6f else 1.0f
        binding.btnGoogleSignUp.alpha = if (loading) 0.6f else 1.0f
    }
}
