package net.kyrptonaught.quickshulker.util.update;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import net.kyrptonaught.quickshulker.QuickShulker;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.util.Util;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.VersionChecker;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.maven.artifact.versioning.ComparableVersion;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateChecker {

    private static final Logger LOGGER = LogManager.getLogger("Quick Shulker Update Checker");
    private static final String CURRENT_VERSION = getCurrentVersion();
    private static final String VERSION_LIST_URL = "https://api.github.com/repos/moranpcy/quickshulker/tags?per_page=100";
    private static final String DOWNLOAD_URL = "https://github.com/MoRanpcy/quickshulker";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().executor(Util.nonCriticalIoPool()).connectTimeout(Duration.ofSeconds(5)).build();
    private static UpdateInfo updateInfo;

    public static UpdateInfo checkForUpdates(boolean onCurrentThread){
        UpdateInfo info = getUpdateInfo();
        if(info != null) return info;
        return onCurrentThread ? checkWithCurrentThread() : checkWithNewThread();
    }

    public static UpdateInfo checkWithNewThread(){
        UpdateInfo info = null;
        ExecutorService executor = createCheckUpdateExecutor();
        try {
            info = executor.submit(UpdateChecker::checkWithCurrentThread).get();
        } catch (ExecutionException e) {
            LOGGER.error("Failed Quick Shulker update check!", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }finally {
            executor.shutdown();
        }
        return info;
    }

    public static UpdateInfo checkWithCurrentThread() {
        UpdateInfo info = null;
        try{
            info = updateInfo = checkUpdate0();
        } catch (IOException e) {
            LOGGER.error("Failed Quick Shulker update check!", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return info;
    }

    public static UpdateInfo checkUpdate() throws IOException, InterruptedException {
        String url = VERSION_LIST_URL;
        List<String> versions = new ArrayList<>();
        String[] curVersion = CURRENT_VERSION.split("-", 3);
        String modVersion = curVersion[0];
        String mcVersion = curVersion[1];
        while(url != null){
            HttpRequest.Builder request = HttpRequest.newBuilder().GET().uri(URI.create(url));
            HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if(status != 200){
                LOGGER.warn("Mod version list responded with a non-200 status: {}!", status);
                return null;
            }
            Gson gson = new GsonBuilder().create();
            List<String> vers = null;
            try {
                vers = gson.fromJson(response.body(), new TypeToken<List<Version>>(){}).stream()
                        .map(Version::getFriendlyString)
                        .filter(name -> {
                            if(!name.endsWith("neo")) return false;
                            String[] name2 = name.split("-", 3);
                            return mcVersion.equals(name2[1]);
                        })
                        .map(name -> name.split("-", 3)[0])
                        .toList();
            }catch(JsonSyntaxException e){
                LOGGER.warn("Received invalid data, aborting loader update check!");
                return null;
            }
            if(!vers.isEmpty()){
                versions.addAll(vers);
            }
            String link = response.headers().firstValue("Link").orElse("");
            Pattern pattern = Pattern.compile("<([^>]+)>; rel=\"next\"");
            Matcher matcher = pattern.matcher(link);
            url = matcher.find() ? matcher.group(1) : null;
        }
        if(versions.isEmpty()) return null;
        String lastVersion = versions.stream().max(Version::compareString).orElse(modVersion);
        if(isNewer(lastVersion, modVersion)){
            LOGGER.debug("Quick Shulker has a update available!");
            return new UpdateInfo(modVersion, lastVersion);
        }
        LOGGER.debug("Quick Shulker is up to date.");
        return null;
    }

    public static UpdateInfo checkUpdate0() throws IOException, InterruptedException {
        String url = VERSION_LIST_URL;
        String lastVersion = null;
        String[] curVersion = CURRENT_VERSION.split("-", 3);
        String modVersion = curVersion[0];
        String mcVersion = curVersion[1];
        while(url != null){
            HttpRequest.Builder request = HttpRequest.newBuilder().GET().uri(URI.create(url));
            HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if(status != 200){
                LOGGER.warn("Mod version list responded with a non-200 status: {}!", status);
                return null;
            }
            JsonElement data = JsonParser.parseString(response.body());
            if(!data.isJsonArray()){
                LOGGER.warn("Received invalid data, aborting loader update check!");
                return null;
            }
            for(JsonElement child : data.getAsJsonArray()){
                if(!(child instanceof JsonObject)) continue;
                JsonObject obj = child.getAsJsonObject();
                Optional<String> name = getString(obj, "name");
                if(name.isEmpty() || !name.get().endsWith("neo")) continue;
                String[] name2 = name.get().split("-", 3);
                if(mcVersion.equals(name2[1])){
                    lastVersion = name2[0];
                    break;
                }
            }
            if(lastVersion == null){
                String link = response.headers().firstValue("Link").orElse("");
                Pattern pattern = Pattern.compile("<([^>]+)>; rel=\"next\"");
                Matcher matcher = pattern.matcher(link);
                url = matcher.find() ? matcher.group(1) : null;
            }else{
                url = null;
            }
        }
        if(lastVersion != null && isNewer(lastVersion, modVersion)){
            LOGGER.debug("Quick Shulker has a update available!");
            return new UpdateInfo(modVersion, lastVersion);
        }
        LOGGER.debug("Quick Shulker is up to date.");
        return null;
    }

    public static String getCurrentVersion() {
        return ModList.get().getModContainerById(QuickShulker.MOD_ID).get().getModInfo().getVersion().toString();
    }

    public static Optional<String> getString(JsonObject obj, String key) {
        if(!obj.has(key)) return Optional.empty();
        JsonElement e = obj.get(key);
        if(!(e instanceof JsonPrimitive) || !((JsonPrimitive) e).isString()) return Optional.empty();
        return Optional.of(e.getAsString());
    }

    public static UpdateInfo getUpdateInfo(){
        return updateInfo;
    }

    public static boolean isNewer(String self, String other) {
        return Version.compareString(self, other) > 0;
    }

    private static <T> HttpResponse<T> send(HttpRequest.Builder request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        request.timeout(Duration.ofSeconds(10));
        return HTTP_CLIENT.send(request.build(), handler);
    }

    private static <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest.Builder request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        request.timeout(Duration.ofSeconds(10));
        return HTTP_CLIENT.sendAsync(request.build(), handler);
    }

    public static ExecutorService createCheckUpdateExecutor(){
        return Executors.newSingleThreadExecutor(r -> new Thread(r, "Quick Shulker Update Checker"));
    }

    public static class UpdateInfo {
        public String curVersion;
        public String lastVersion;

        public UpdateInfo(String curVersion, String lastVersion) {
            this.curVersion = curVersion;
            this.lastVersion = lastVersion;
        }

        public boolean isUpdateAvailable() {
            return true;
        }

        public Component getUpdateMessage() {
            return Component.translatable("key.quickshulker.update.updateText", Component.translatable("key.category.quickshulker.main").withStyle(ChatFormatting.BOLD)).append(" ")
                    .append(Component.translatable(
                            "key.quickshulker.update.version",
                            Component.literal(this.lastVersion)
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.UNDERLINE)
                                    .withStyle(style -> style.withHoverEvent(new HoverEvent.ShowText(Component.translatable("key.quickshulker.update.check"))))
                                    .withStyle(style -> style.withClickEvent(new ClickEvent.OpenUrl(URI.create(getDownloadLink()))))
                    ));
        }

        public String getDownloadLink() {
            return UpdateChecker.DOWNLOAD_URL;
        }
    }

    public static void onInit() {
        Util.nonCriticalIoPool().execute(() -> {
            UpdateInfo info = checkForUpdates(false);
            if (info == null) return;
            try {
                Field field = VersionChecker.class.getDeclaredField("RESULTS");
                field.setAccessible(true);
                Object obj = field.get(null);
                Map<IModInfo, VersionChecker.CheckResult> results = (Map<IModInfo, VersionChecker.CheckResult>) obj;
                IModInfo modInfo = ModList.get().getModContainerById(QuickShulker.MOD_ID).get().getModInfo();
                VersionChecker.CheckResult result = new VersionChecker.CheckResult(
                        VersionChecker.Status.OUTDATED,
                        new ComparableVersion(info.lastVersion),
                        Collections.emptyMap(),
                        info.getDownloadLink());
                results.put(modInfo, result);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static void onLocalPlayerLoggedIn(){
        if(QuickShulker.getConfig().checkUpdate) {
            Util.nonCriticalIoPool().execute(() -> {
                Minecraft client = Minecraft.getInstance();
                UpdateInfo info = checkForUpdates(false);
				if(info == null) return;
                client.execute(() -> client.gui.hud.getChat().addClientSystemMessage(info.getUpdateMessage()));
            });
        }
    }
}
