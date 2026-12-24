package me.duquee.createutilities.blocks.voidtypes;

import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class VoidStorageData<T> extends SavedData {

    protected final Map<NetworkKey, T> storages = new HashMap<>();

    public T computeStorageIfAbsent(NetworkKey key, Function<NetworkKey, T> function) {
        return storages.computeIfAbsent(key, function);
    }

    protected boolean pruneEmptyOnSave() {
        return false;
    }

    public @NotNull CompoundTag save(@NotNull CompoundTag tag,
                                     Function<T, Boolean> isEmpty,
                                     Function<T, CompoundTag> serializeNBT) {
        Iterator<Map.Entry<NetworkKey, T>> iterator = storages.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<NetworkKey, T> entry = iterator.next();
            T storage = entry.getValue();
            if (isEmpty.apply(storage)) {
                if (pruneEmptyOnSave()) iterator.remove();
                continue;
            }
            tag.put(entry.getKey().toString(), serializeNBT.apply(storage));
        }
        return tag;
    }

    public static <T, S extends VoidStorageData<T>> S load(CompoundTag tag,
                                                           Supplier<S> storageDataSupplier,
                                                           Function<NetworkKey, T> storageSupplier,
                                                           BiConsumer<T, CompoundTag> deserializeNBT) {
        S data = storageDataSupplier.get();
        tag.getAllKeys().forEach(k -> {
            NetworkKey key = NetworkKey.fromString(k);
            // 非法 key（fromString 已记录日志）直接跳过，避免读档崩溃
            if (key == null) return;
            T inventory = storageSupplier.apply(key);
            deserializeNBT.accept(inventory, tag.getCompound(k));
            data.storages.put(key, inventory);
        });
        return data;
    }

}