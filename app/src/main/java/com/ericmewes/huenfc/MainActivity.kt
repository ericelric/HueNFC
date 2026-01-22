package com.ericmewes.huenfc

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.lifecycleScope
import com.ericmewes.huenfc.data.PrefsRepository
import com.ericmewes.huenfc.network.HueRepository
import com.ericmewes.huenfc.nfc.NfcManager
import com.ericmewes.huenfc.ui.MainApp
import com.ericmewes.huenfc.ui.theme.HueNFCTheme
import com.ericmewes.huenfc.viewmodel.MainViewModel
import com.ericmewes.huenfc.viewmodel.MainViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {

    private var nfcAdapter: NfcAdapter? = null
    
    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(
            NfcManager(),
            HueRepository(),
            PrefsRepository(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            HueNFCTheme {
                // Monitor autoCloseRequested from the ViewModel
                LaunchedEffect(viewModel.autoCloseRequested) {
                    if (viewModel.autoCloseRequested) {
                        delay(3000)
                        if (viewModel.autoCloseRequested) {
                            finish()
                        }
                    }
                }
                
                MainApp(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        tag?.let { viewModel.processTag(it) }
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableReaderMode(
            this, 
            this, 
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS, 
            null
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    override fun onTagDiscovered(tag: Tag?) {
        tag?.let {
            if (viewModel.isWriteMode) {
                viewModel.formatTag(it, packageName)
            } else {
                viewModel.processTag(it)
            }
        }
    }
}
