# Rajouri Truck Mafia — Phone se APK Kaise Banayein (GitHub Actions)

1. AI Studio se project **ZIP download** karo (ya seedha **Push to GitHub** button dabao).
2. Apne phone ke browser mein **github.com** kholo aur login karo.
3. Naya private/public repo banao (naam rakho: `RajouriTruckMafia`).
4. ZIP ko unzip karke saari files (`.github` folder samet) repo mein upload karo.
5. Upar **Actions** tab par tap karo.
6. **"Build Rajouri Truck Mafia APK"** workflow select karo → **Run workflow** dabao.
7. 3–5 minute wait karo. Green tick ✅ aate hi workflow kholo.
8. Neeche **Artifacts** section mein **`RajouriTruckMafia-debug-apk`** par tap karke APK download karo.
9. Phone mein APK install karo (Unknown Sources allow karke) aur khelna shuru karo!

## Claude ke 3D Models Kaise Jodein
- Vehicle `.glb` files daalo: `app/src/main/assets/models/`
  (`truck_dumper.glb`, `truck_beast.glb`, `police_suv.glb`, `traffic_car.glb`, `traffic_van.glb`)
- Map `.glb` chunks + `map.json` daalo: `app/src/main/assets/maps/`
- Details ke liye dekho: `app/src/main/assets/maps/MAP_SCHEMA.md` aur `app/src/main/assets/models/README.md`.
