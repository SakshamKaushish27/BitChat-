## BITCHAT ##
An Android messaging app for offline communication during disasters and network outages. Two phones exchange text messages directly over Bluetooth, with no internet, SIM, or central server needed. A backend for message sync and online member lists is planned.

## Status ##
| Feature | Status |
|---|---|
| Direct phone-to-phone chat over Bluetooth (paired devices) | Working (MVP) |
| Server + client roles on every device | Working |
| Bluetooth permission handling (Android 6 to 14) | Working |
| Local message storage (Room/SQLite) | Planned |
| Backend API (Node.js + MySQL) | Planned |
| Online member list + message sync | Planned |
| Message encryption | Planned |
| Mesh relay (multi-hop) | Planned |
| BLE (Low Energy) discovery without pairing | Planned |
| Nostr / Noise protocol integration | Future |

The current MVP uses Bluetooth Classic (RFCOMM) sockets, so phones must be paired in Android Bluetooth settings first. Moving to BLE for pairing-free discovery is on the roadmap.

## Current Development ##
The app as of now is capable of connecting with new devices one at a time and can also retain memory about their chat. It shows the timestamp of when the message was transferred or received. Retaining memory was a difficult part because I was unable to store the data in database. I planned to have a serverless service so in order to achieve this I made the app store data locally on the device itself. But I am worried about the high usage of storage so currently it is planned to work for emergency and vulnerable situtaion.


## Screenshots ##

<img width="738" height="1600" alt="image" src="https://github.com/user-attachments/assets/92be24fa-2f97-4c78-ba52-c21533b3f3fe" />
<img width="738" height="1600" alt="image" src="https://github.com/user-attachments/assets/d6d52405-d4ef-4ad8-8f81-f0333bf58763" />
