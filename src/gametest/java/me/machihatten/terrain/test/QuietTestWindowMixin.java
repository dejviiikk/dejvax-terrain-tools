package me.machihatten.terrain.test;

import com.mojang.blaze3d.platform.Window;
import com.mojang.renderpearl.api.device.GpuBackend;
import org.lwjgl.sdl.*;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test-only: create hidden, position on a detected secondary display, then show without activation. */
@Mixin(Window.class)
public abstract class QuietTestWindowMixin {
    @Shadow public abstract long handle();
    @Shadow private int x;
    @Shadow private int y;
    @Shadow private int windowedX;
    @Shadow private int windowedY;
    @Unique private boolean terrain$shown;
    @Redirect(method="createWindow",at=@At(value="INVOKE",target="Lcom/mojang/renderpearl/api/device/GpuBackend;createWindow(Ljava/lang/String;IIJ)J"))
    private long terrain$hidden(GpuBackend backend,String title,int width,int height,long flags){
        SDLHints.SDL_SetHint("SDL_WINDOW_ACTIVATE_WHEN_SHOWN","0");
        return backend.createWindow(title,width,height,flags|SDLVideo.SDL_WINDOW_HIDDEN);
    }
    @Inject(method="<init>",at=@At("RETURN"))
    private void terrain$showWithoutFocus(CallbackInfo ci){
        if(terrain$shown)return;terrain$shown=true;
        try(var stack=MemoryStack.stackPush()){
            var displays=SDLVideo.SDL_GetDisplays();int primary=SDLVideo.SDL_GetPrimaryDisplay();
            if(displays!=null)for(int index=0;index<displays.remaining();index++){
                int display=displays.get(index);if(display==primary)continue;
                SDL_Rect bounds=SDL_Rect.malloc(stack);
                if(SDLVideo.SDL_GetDisplayUsableBounds(display,bounds)){
                    x=windowedX=bounds.x()+32;y=windowedY=bounds.y()+32;
                    SDLVideo.SDL_SetWindowPosition(handle(),x,y);break;
                }
            }
        }
        SDLVideo.SDL_ShowWindow(handle());
    }
}
