// Lucian UX/UI Prompt #420 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#420
package com.contentautomation.ui.screens
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.contentautomation.ui.LunoText as Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contentautomation.data.db.entity.PipelineJob
import com.contentautomation.ui.components.ScreenColumn
import com.contentautomation.ui.models.AppError

private data class HomeFeature(val title:String,val description:String,val icon:ImageVector,val tileColor:Color,val iconColor:Color,val motion:Int)

@Composable
fun HomeScreen(
 systemOn:Boolean, appVersion:String, errors:List<AppError>, jobs:List<PipelineJob>,
 onToggleSystem:()->Unit, onOpenEditor:()->Unit, onOpenWork:()->Unit, onOpenChat:()->Unit, onOpenDownload:()->Unit,
 onErrorAction:(AppError)->Unit, onDeleteError:(String)->Unit, onClearErrors:()->Unit
) {
 val context=LocalContext.current
 val uriHandler=LocalUriHandler.current
 val reduceMotion=remember(context){runCatching{Settings.Global.getFloat(context.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f}.getOrDefault(false)}
 val features=listOf(
  HomeFeature("Công việc","Theo dõi và quản lý tác vụ tự động",Icons.Outlined.WorkOutline,Color(0xFFE7F0F8),Color(0xFF3986C8),0),
  HomeFeature("Chat","Trò chuyện và trao đổi trực tiếp",Icons.Outlined.ChatBubbleOutline,Color(0xFFE7F0F8),Color(0xFF3986C8),1),
  HomeFeature("Cộng đồng","Cộng đồng TikTok cập nhật và báo lỗi",Icons.Outlined.MusicNote,Color(0xFFE7F0F8),Color(0xFF3986C8),2),
  HomeFeature("Tải video","Nhận dạng và tải video từ liên kết",Icons.Outlined.Download,Color(0xFFE7F0F8),Color(0xFF3986C8),3)
 )
 ScreenColumn {
  Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(16.dp)) {
   Spacer(Modifier.height(32.dp)) // Hạ khung Không gian sáng tạo xuống khoảng 2 cm
   Box(Modifier.fillMaxWidth().aspectRatio(19f/6f).clip(RoundedCornerShape(20.dp))
     .background(Brush.linearGradient(listOf(Color(0xFFE8EDF2),Color(0xFFF3F4F5),Color(0xFFF3F4F5))))
    .clickable(onClick=onOpenEditor)
    .padding(horizontal=18.dp,vertical=12.dp),contentAlignment=Alignment.CenterStart) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
     Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
      Text("MUCHI STUDIO",style=MaterialTheme.typography.labelMedium,color=Color(0xFF3986C8),fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
      Text("Không gian sáng tạo của bạn",style=MaterialTheme.typography.titleMedium,color=Color(0xFF20252B),fontWeight=FontWeight.SemiBold)
     }
     Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha=.76f)).padding(horizontal=10.dp,vertical=7.dp)) {
      Text(if(appVersion.startsWith("v",true)) appVersion else "v$appVersion",fontSize=11.sp,color=Color(0xFF3986C8),fontWeight=FontWeight.Bold)
     }
    }
   }
   Spacer(Modifier.height(48.dp)) // Hạ cụm 4 khung xuống khoảng 3 cm
   BoxWithConstraints(Modifier.fillMaxWidth()) {
    val gap=10.dp
    val tileWidth=(maxWidth-gap)/2
    Column(verticalArrangement=Arrangement.spacedBy(gap)) {
     features.chunked(2).forEach { pair ->
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(gap)) {
       pair.forEach { feature ->
        val action:()->Unit=when(feature.motion) {
         0->onOpenWork
         1->onOpenChat
         2->({uriHandler.openUri("https://www.tiktok.com/@tyty_99_4")})
         else->onOpenDownload
        }
        FeatureTile(feature,reduceMotion,Modifier.width(tileWidth),action)
       }
      }
     }
    }
   }

  }
 }
}

@Composable
private fun FeatureTile(feature:HomeFeature,reduceMotion:Boolean,modifier:Modifier=Modifier,onClick:()->Unit) {
 val interaction=remember{MutableInteractionSource()}
 val hovered by interaction.collectIsHoveredAsState()
 val focused by interaction.collectIsFocusedAsState()
 val pressed by interaction.collectIsPressedAsState()
 val active = hovered || focused || pressed
 val lift by animateFloatAsState(if(active)-4f else 0f,tween(if(reduceMotion)0 else 500,easing=FastOutSlowInEasing),label="tileLift")
 val motion by animateFloatAsState(if(active)1f else 0f,tween(if(reduceMotion)0 else when(feature.motion) { 1 -> 700; 2 -> 550; 3 -> 800; else -> 600 },easing=FastOutSlowInEasing),label="iconMotion")
 val shape=RoundedCornerShape(18.dp)
 Card(modifier=modifier.heightIn(min=132.dp).graphicsLayer{translationY=lift}.hoverable(interaction)
  .focusable(interactionSource=interaction).clickable(interactionSource=interaction,indication=null,role=Role.Button,onClick=onClick)
  .shadow(if(active&&!reduceMotion)12.dp else 1.dp,shape),shape=shape,
  colors=CardDefaults.cardColors(containerColor=Color(0xFFFFFFFF)),elevation=CardDefaults.cardElevation(0.dp)) {
  Column(Modifier.fillMaxSize().padding(13.dp),verticalArrangement=Arrangement.SpaceBetween) {
   Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (isSystemInDarkTheme()) feature.iconColor.copy(alpha=.18f) else feature.tileColor),contentAlignment=Alignment.Center) {
    val iconModifier=when(feature.motion) {
     0->Modifier.graphicsLayer{translationX=3f*motion;translationY=3f*motion}
     1->Modifier.graphicsLayer{rotationZ=90f*motion;scaleX=1f+.12f*motion;scaleY=1f+.12f*motion}
     2->Modifier.graphicsLayer{rotationZ=-6f*motion;scaleX=1f+.15f*motion;scaleY=1f+.15f*motion}
     else->Modifier.graphicsLayer{translationY=-3f*motion}
    }
    Icon(feature.icon,contentDescription=null,tint=feature.iconColor,modifier=iconModifier.size(22.dp))
   }
   Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
    Text(feature.title,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=Color(0xFF20252B))
    Text(feature.description,style=MaterialTheme.typography.bodySmall,color=Color(0xFF626B75),lineHeight=15.sp)
   }
  }
 }
}
