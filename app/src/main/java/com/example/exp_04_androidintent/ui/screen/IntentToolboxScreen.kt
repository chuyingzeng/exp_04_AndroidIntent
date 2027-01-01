package com.example.exp_04_androidintent.ui.screen

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.exp_04_androidintent.R
import com.example.exp_04_androidintent.ui.theme.Exp_04_AndroidIntentTheme
import androidx.core.net.toUri

/** 实验二：通过隐式 Intent 调用系统应用 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntentToolboxScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.exp2_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolButton(R.string.exp2_open_web, R.string.exp2_open_web_desc) {
                // ACTION_VIEW + https 地址，由系统匹配浏览器
                context.startIntentSafely(
                    Intent(Intent.ACTION_VIEW, "https://developer.android.com/".toUri())
                )
            }
            ToolButton(R.string.exp2_dial, R.string.exp2_dial_desc) {
                // ACTION_DIAL 只打开拨号盘并填入号码，不会直接拨出
                context.startIntentSafely(
                    Intent(Intent.ACTION_DIAL, "tel:10086".toUri())
                )
            }
            ToolButton(R.string.exp2_sms, R.string.exp2_sms_desc) {
                // ACTION_SENDTO + smsto 协议，预填收件人与短信正文
                context.startIntentSafely(
                    Intent(Intent.ACTION_SENDTO, "smsto:10086".toUri()).apply {
                        putExtra("sms_body", "这是一条由 Intent 工具箱预填的测试短信。")
                    }
                )
            }
            ToolButton(R.string.exp2_map, R.string.exp2_map_desc) {
                // geo 协议携带经纬度与查询关键字，由地图应用解析
                context.startIntentSafely(
                    Intent(
                        Intent.ACTION_VIEW,
                        "geo:0,0?q=${Uri.encode("北京天安门广场")}".toUri()
                    )
                )
            }
            ToolButton(R.string.exp2_mail, R.string.exp2_mail_desc) {
                // mailto 属于 opaque URI，主题与正文需编码进查询参数，
                // Gmail 等客户端不会读取 EXTRA_SUBJECT / EXTRA_TEXT
                val subject = Uri.encode("关于 Intent 实验的邮件")
                val body = Uri.encode("这是一封由隐式 Intent 预填的邮件。")
                context.startIntentSafely(
                    Intent(
                        Intent.ACTION_SENDTO,
                        "mailto:service@example.com?subject=$subject&body=$body".toUri()
                    )
                )
            }
            ToolButton(R.string.exp2_share, R.string.exp2_share_desc) {
                // ACTION_SEND + MIME Type，由系统弹出分享面板
                context.startIntentSafely(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "我正在完成 Android Intent 实验。")
                    }
                )
            }
            ToolButton(R.string.exp2_settings, R.string.exp2_settings_desc) {
                context.startIntentSafely(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }
}

@Composable
private fun ToolButton(
    @StringRes labelRes: Int,
    @StringRes descriptionRes: Int,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = stringResource(descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

/** 目标应用缺失时 startActivity 会抛出 ActivityNotFoundException，统一兜底提示 */
private fun Context.startIntentSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.exp2_no_app, Toast.LENGTH_SHORT).show()
    }
}

@Preview(showBackground = true)
@Composable
private fun IntentToolboxScreenPreview() {
    Exp_04_AndroidIntentTheme {
        IntentToolboxScreen(onBack = {})
    }
}
