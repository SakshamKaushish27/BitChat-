## BITCHAT ##
An Android messaging app for offline communication during disasters and network outages. Two phones exchange text messages directly over Bluetooth, with no internet, SIM, or central server needed. A backend for message sync and online member lists is planned.
||Feature ||Status||
||Direct phone-to-phone chat over Bluetooth (paired devices) ||Working (MVP)||
||Server + client roles on every device ||	Working||
||Bluetooth permission handling (Android 6 to 14) || Working||

The current MVP uses Bluetooth Classic (RFCOMM) sockets, so phones must be paired in Android Bluetooth settings first. Moving to BLE for pairing-free discovery is on the roadmap.
