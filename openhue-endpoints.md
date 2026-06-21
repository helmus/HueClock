# OpenHue CLIP v2 — Endpoint Index

Condensed from `openhue-openapi.yaml` (paths section) for fast lookup.
Total operations: 133

| Method | Path | Summary | operationId |
|--------|------|---------|-------------|
| POST | `/api` | Authenticate | authenticate |
| GET | `/clip/v2/resource` | List resources | getResources |
| GET | `/clip/v2/resource/behavior_instance` | List behavior instance | getBehaviorInstances |
| GET | `/clip/v2/resource/behavior_instance/{behaviorInstanceId}` | Get behavior instance | getBehaviorInstance |
| PUT | `/clip/v2/resource/behavior_instance/{behaviorInstanceId}` | Update behavior instance | updateBehaviorInstance |
| GET | `/clip/v2/resource/behavior_script` | List behavior script | getBehaviorScripts |
| GET | `/clip/v2/resource/behavior_script/{behaviorScriptId}` | Get behavior script | getBehaviorScript |
| PUT | `/clip/v2/resource/behavior_script/{behaviorScriptId}` | Update behavior script | updateBehaviorScript |
| GET | `/clip/v2/resource/bell_button` | List bell buttons | getBellButtons |
| GET | `/clip/v2/resource/bell_button/{bellButtonId}` | Get bell button | getBellButton |
| PUT | `/clip/v2/resource/bell_button/{bellButtonId}` | Update bell button | updateBellButton |
| GET | `/clip/v2/resource/bridge` | List bridges | getBridges |
| GET | `/clip/v2/resource/bridge/{bridgeId}` | Get bridge | getBridge |
| PUT | `/clip/v2/resource/bridge/{bridgeId}` | Update bridge | updateBridge |
| GET | `/clip/v2/resource/bridge_home` | List bridge homes | getBridgeHomes |
| GET | `/clip/v2/resource/bridge_home/{bridgeHomeId}` | Get bridge home | getBridgeHome |
| GET | `/clip/v2/resource/button` | List buttons | getButtons |
| GET | `/clip/v2/resource/button/{buttonId}` | Get button | getButton |
| PUT | `/clip/v2/resource/button/{buttonId}` | Update button | updateButton |
| GET | `/clip/v2/resource/camera_motion` | List camera motion sensors | getCameraMotions |
| GET | `/clip/v2/resource/camera_motion/{cameraMotionId}` | Get camera motion | getCameraMotion |
| PUT | `/clip/v2/resource/camera_motion/{cameraMotionId}` | Update camera motion | updateCameraMotion |
| GET | `/clip/v2/resource/contact` | List contact sensors | getContacts |
| GET | `/clip/v2/resource/contact/{contactId}` | Get contact sensor | getContact |
| PUT | `/clip/v2/resource/contact/{contactId}` | Update contact sensor | updateContact |
| GET | `/clip/v2/resource/convenience_area_motion` | List convenience area motion sensors | getConvenienceAreaMotions |
| GET | `/clip/v2/resource/convenience_area_motion/{convenienceAreaMotionId}` | Get convenience area motion | getConvenienceAreaMotion |
| PUT | `/clip/v2/resource/convenience_area_motion/{convenienceAreaMotionId}` | Update convenience area motion | updateConvenienceAreaMotion |
| GET | `/clip/v2/resource/device` | List devices | getDevices |
| GET | `/clip/v2/resource/device/{deviceId}` | Get device | getDevice |
| PUT | `/clip/v2/resource/device/{deviceId}` | Update device | updateDevice |
| DELETE | `/clip/v2/resource/device/{deviceId}` | Delete Device | deleteDevice |
| GET | `/clip/v2/resource/device_power` | List device powers | getDevicePowers |
| GET | `/clip/v2/resource/device_power/{deviceId}` | Get device power | getDevicePower |
| GET | `/clip/v2/resource/device_software_update` | List device software update | getDeviceSoftwareUpdates |
| GET | `/clip/v2/resource/device_software_update/{deviceSoftwareUpdateId}` | Get device software update | getDeviceSoftwareUpdate |
| PUT | `/clip/v2/resource/device_software_update/{deviceSoftwareUpdateId}` | Update device software update | updateDeviceSoftwareUpdate |
| GET | `/clip/v2/resource/entertainment` | List entertainment | getEntertainments |
| GET | `/clip/v2/resource/entertainment/{entertainmentId}` | Get entertainment | getEntertainment |
| PUT | `/clip/v2/resource/entertainment/{entertainmentId}` | Update entertainment | updateEntertainment |
| GET | `/clip/v2/resource/entertainment_configuration` | List entertainment configuration | getEntertainmentConfigurations |
| GET | `/clip/v2/resource/entertainment_configuration/{entertainmentConfigurationId}` | Get entertainment configuration | getEntertainmentConfiguration |
| PUT | `/clip/v2/resource/entertainment_configuration/{entertainmentConfigurationId}` | Update entertainment configuration | updateEntertainmentConfiguration |
| GET | `/clip/v2/resource/geofence_client` | List geofence client | getGeofenceClients |
| GET | `/clip/v2/resource/geofence_client/{geofenceClientId}` | Get geofence client | getGeofenceClient |
| PUT | `/clip/v2/resource/geofence_client/{geofenceClientId}` | Update geofence client | updateGeofenceClient |
| GET | `/clip/v2/resource/geolocation` | List geolocation | getGeolocations |
| GET | `/clip/v2/resource/geolocation/{geolocationId}` | Get geolocation | getGeolocation |
| PUT | `/clip/v2/resource/geolocation/{geolocationId}` | Update geolocation | updateGeolocation |
| GET | `/clip/v2/resource/grouped_light` | List grouped lights | getGroupedLights |
| GET | `/clip/v2/resource/grouped_light/{groupedLightId}` | Get grouped light | getGroupedLight |
| PUT | `/clip/v2/resource/grouped_light/{groupedLightId}` | Update grouped light | updateGroupedLight |
| GET | `/clip/v2/resource/grouped_light_level` | List grouped light level sensors | getGroupedLightLevels |
| GET | `/clip/v2/resource/grouped_light_level/{groupedLightLevelId}` | Get grouped light level | getGroupedLightLevel |
| PUT | `/clip/v2/resource/grouped_light_level/{groupedLightLevelId}` | Update grouped light level | updateGroupedLightLevel |
| GET | `/clip/v2/resource/grouped_motion` | List grouped motion sensors | getGroupedMotions |
| GET | `/clip/v2/resource/grouped_motion/{groupedMotionId}` | Get grouped motion | getGroupedMotion |
| PUT | `/clip/v2/resource/grouped_motion/{groupedMotionId}` | Update grouped motion | updateGroupedMotion |
| GET | `/clip/v2/resource/homekit` | List HomeKit | getHomekits |
| GET | `/clip/v2/resource/homekit/{homekitId}` | Get homekit | getHomekit |
| PUT | `/clip/v2/resource/homekit/{homekitId}` | Update homekit | updateHomekit |
| GET | `/clip/v2/resource/light` | List lights | getLights |
| GET | `/clip/v2/resource/light/{lightId}` | Get light | getLight |
| PUT | `/clip/v2/resource/light/{lightId}` | Update light | updateLight |
| GET | `/clip/v2/resource/light_level` | List light levels | getLightLevels |
| GET | `/clip/v2/resource/light_level/{lightId}` | Get light | getLightLevel |
| PUT | `/clip/v2/resource/light_level/{lightId}` | Update light | updateLightLevel |
| GET | `/clip/v2/resource/matter` | List Matter | getMatters |
| GET | `/clip/v2/resource/matter/{matterId}` | Get matter | getMatter |
| PUT | `/clip/v2/resource/matter/{matterId}` | Update matter | updateMatter |
| GET | `/clip/v2/resource/matter_fabric` | List Matter fabric | getMatterFabrics |
| GET | `/clip/v2/resource/matter_fabric/{matterFabricId}` | Get matter fabric | getMatterFabric |
| PUT | `/clip/v2/resource/matter_fabric/{matterFabricId}` | Update matter fabric | updateMatterFabric |
| GET | `/clip/v2/resource/motion` | List motion sensors | getMotionSensors |
| GET | `/clip/v2/resource/motion/{motionId}` | Get motion sensor | getMotionSensor |
| PUT | `/clip/v2/resource/motion/{motionId}` | Update Motion Sensor | updateMotionSensor |
| GET | `/clip/v2/resource/motion_area_candidate` | List motion area candidates | getMotionAreaCandidates |
| GET | `/clip/v2/resource/motion_area_candidate/{motionAreaCandidateId}` | Get motion area candidate | getMotionAreaCandidate |
| PUT | `/clip/v2/resource/motion_area_candidate/{motionAreaCandidateId}` | Update motion area candidate | updateMotionAreaCandidate |
| GET | `/clip/v2/resource/motion_area_configuration` | List motion area configurations | getMotionAreaConfigurations |
| GET | `/clip/v2/resource/motion_area_configuration/{motionAreaConfigurationId}` | Get motion area configuration | getMotionAreaConfiguration |
| PUT | `/clip/v2/resource/motion_area_configuration/{motionAreaConfigurationId}` | Update motion area configuration | updateMotionAreaConfiguration |
| GET | `/clip/v2/resource/relative_rotary` | List relative rotary controls | getRelativeRotaries |
| GET | `/clip/v2/resource/relative_rotary/{relativeRotaryId}` | Get relative rotary | getRelativeRotary |
| PUT | `/clip/v2/resource/relative_rotary/{relativeRotaryId}` | Update relative rotary | updateRelativeRotary |
| GET | `/clip/v2/resource/room` | List rooms | getRooms |
| POST | `/clip/v2/resource/room` | Create room | createRoom |
| GET | `/clip/v2/resource/room/{roomId}` | Get room | getRoom |
| PUT | `/clip/v2/resource/room/{roomId}` | Update room | updateRoom |
| DELETE | `/clip/v2/resource/room/{roomId}` | Delete room | deleteRoom |
| GET | `/clip/v2/resource/scene` | List scenes | getScenes |
| POST | `/clip/v2/resource/scene` | Create a new scene | createScene |
| GET | `/clip/v2/resource/scene/{sceneId}` | Get a scene | getScene |
| PUT | `/clip/v2/resource/scene/{sceneId}` | Update a scene | updateScene |
| DELETE | `/clip/v2/resource/scene/{sceneId}` | Delete a scene | deleteScene |
| GET | `/clip/v2/resource/security_area_motion` | List security area motion sensors | getSecurityAreaMotions |
| GET | `/clip/v2/resource/security_area_motion/{securityAreaMotionId}` | Get security area motion | getSecurityAreaMotion |
| PUT | `/clip/v2/resource/security_area_motion/{securityAreaMotionId}` | Update security area motion | updateSecurityAreaMotion |
| GET | `/clip/v2/resource/service_group` | List service group | getServiceGroups |
| GET | `/clip/v2/resource/service_group/{serviceGroupId}` | Get service group | getServiceGroup |
| PUT | `/clip/v2/resource/service_group/{serviceGroupId}` | Update service group | updateServiceGroup |
| GET | `/clip/v2/resource/smart_scene` | List smart scenes | getSmartScenes |
| POST | `/clip/v2/resource/smart_scene` | Create a new smart scene | createSmartScene |
| GET | `/clip/v2/resource/smart_scene/{sceneId}` | Get a smart scene | getSmartScene |
| PUT | `/clip/v2/resource/smart_scene/{sceneId}` | Update a smart scene | updateSmartScene |
| DELETE | `/clip/v2/resource/smart_scene/{sceneId}` | Delete a smart scene | deleteSmartScene |
| GET | `/clip/v2/resource/speaker` | List speaker | getSpeakers |
| GET | `/clip/v2/resource/speaker/{speakerId}` | Get speaker | getSpeaker |
| PUT | `/clip/v2/resource/speaker/{speakerId}` | Update speaker | updateSpeaker |
| GET | `/clip/v2/resource/tamper` | List tamper sensors | getTampers |
| GET | `/clip/v2/resource/tamper/{tamperId}` | Get tamper sensor | getTamper |
| PUT | `/clip/v2/resource/tamper/{tamperId}` | Update tamper sensor | updateTamper |
| GET | `/clip/v2/resource/temperature` | List temperatures | getTemperatures |
| GET | `/clip/v2/resource/temperature/{temperatureId}` | Get temperature sensor information | getTemperature |
| PUT | `/clip/v2/resource/temperature/{temperatureId}` | Update temperature sensor | updateTemperature |
| GET | `/clip/v2/resource/wifi_connectivity` | List WiFi connectivity | getWifiConnectivities |
| GET | `/clip/v2/resource/wifi_connectivity/{wifiConnectivityId}` | Get WiFi connectivity | getWifiConnectivity |
| PUT | `/clip/v2/resource/wifi_connectivity/{wifiConnectivityId}` | Update WiFi connectivity | updateWifiConnectivity |
| GET | `/clip/v2/resource/zgp_connectivity` | List ZGP connectivity | getZgpConnectivities |
| GET | `/clip/v2/resource/zgp_connectivity/{zgpConnectivityId}` | Get ZGP connectivity | getZgpConnectivity |
| PUT | `/clip/v2/resource/zgp_connectivity/{zgpConnectivityId}` | Update ZGP connectivity | updateZgpConnectivity |
| GET | `/clip/v2/resource/zigbee_connectivity` | List zigbee connectivity | getZigbeeConnectivities |
| GET | `/clip/v2/resource/zigbee_connectivity/{zigbeeConnectivityId}` | Get zigbee connectivity | getZigbeeConnectivity |
| PUT | `/clip/v2/resource/zigbee_connectivity/{zigbeeConnectivityId}` | Update zigbee connectivity | updateZigbeeConnectivity |
| GET | `/clip/v2/resource/zigbee_device_discovery` | List zigbee device discovery | getZigbeeDeviceDiscoveries |
| GET | `/clip/v2/resource/zigbee_device_discovery/{zigbeeDeviceDiscoveryId}` | Get zigbee device discovery | getZigbeeDeviceDiscovery |
| PUT | `/clip/v2/resource/zigbee_device_discovery/{zigbeeDeviceDiscoveryId}` | Update zigbee device discovery | updateZigbeeDeviceDiscovery |
| GET | `/clip/v2/resource/zone` | List zones | getZones |
| POST | `/clip/v2/resource/zone` | Create zone | createZone |
| GET | `/clip/v2/resource/zone/{zoneId}` | Get Zone | getZone |
| PUT | `/clip/v2/resource/zone/{zoneId}` | Update Zone | updateZone |
| DELETE | `/clip/v2/resource/zone/{zoneId}` | Delete Zone | deleteZone |
| GET | `/eventstream/clip/v2` | Get Events | getEventStream |
