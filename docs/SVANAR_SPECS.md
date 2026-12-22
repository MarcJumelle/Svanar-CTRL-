# HIFIMAN Svanar Wireless (1re génération) — Référence matérielle

## Spécifications vérifiées

| Caractéristique | Valeur |
| :--- | :--- |
| Réponse en fréquence | `10 Hz – 35 kHz` |
| Transducteur | Dynamique *Topology* (membrane à dépôt nanoparticulaire) |
| Conversion audio | DAC R2R *Himalaya* intégré |
| Bluetooth | `5.2` (portée nominale ~15 m) |
| Codecs | `LDAC`, `AAC`, `SBC` |
| Réduction active (ANC) | Jusqu’à `35 dB` |
| Autonomie Hi-Fi | Jusqu’à `4 h` |
| Autonomie ANC | Jusqu’à `6 h` |
| Autonomie Transparence | Jusqu’à `7 h` |
| Temps de charge | `~1 h` (écouteurs) / `~3 h` (boîtier) |
| Étanchéité | `IPX5` |

## Commandes tactiles officielles

- **1 toucher (G ou D)** : Lecture / Pause
- **2 touchers (G ou D)** : Piste précédente / Décrocher ou raccrocher un appel
- **3 touchers (G ou D)** : Piste suivante
- **Appui long 3 s (Gauche)** : Changer de mode (Hi-Fi → ANC → Transparence) — *les deux écouteurs doivent être portés*
- **Appui long 3 s (Droit)** : Assistant vocal
- **Appui long 3 s (G ou D, appel entrant)** : Rejeter l’appel

## Protocole BLE vérifié (`0xFF77`)

- **Service GATT** : `0000ff77-0000-1000-8000-00805f9b34fb` (`0xFF77`)
- **Écriture** : `0000ff88-0000-1000-8000-00805f9b34fb` (`0xFF88`, `WRITE NO RESPONSE`) — **vérifié sur matériel réel** pour basculer Hi-Fi / ANC / Transparence.
- **Notifications** : `0000ff99-0000-1000-8000-00805f9b34fb` (`0xFF99`, `NOTIFY`) — renvoie l’état actif (9 octets).
- **Trame (9 octets)** : `FE 06 00 00 02 <MODE> 00 <CRC16>` avec `CRC-16/CCITT-FALSE` (`poly 0x1021`, `init 0xFFFF`, big-endian) sur les octets `0..6` :
  - Hi-Fi (`0x00`) : `FE-06-00-00-02-00-00-0F-5F`
  - ANC (`0x01`) : `FE-06-00-00-02-01-00-3C-6E`
  - Transparence (`0x02`) : `FE-06-00-00-02-02-00-69-3D`

## Limitations connues

- Aucun événement observé sur `0xFF99` lors de la mise en boîtier d’un ou des deux écouteurs : les niveaux de batterie séparés (gauche / droit / boîtier) ne sont pas transmis via ce canal.
- Le pourcentage de batterie transmis via HFP est généralement un palier global rapporté par le firmware Bluetooth (souvent par pas de 10 %).
- Le service `0x7033` (Airoha RACE) est bas niveau (SDK/firmware) : ne pas y écrire de commandes non vérifiées.
