# VM1
curl "http://192.168.64.8:7011/getResources?param1=R1&param2=R5" &
sleep 0.5

# VM2
curl "http://192.168.64.10:7012/getResources?param1=R2&param2=R1" &
sleep 0.5

# VM3
curl "http://192.168.64.9:7013/getResources?param1=R3&param2=R2" &
sleep 0.5

# VM4
curl "http://192.168.64.12:7014/getResources?param1=R4&param2=R3" &
sleep 0.5

# VM5
curl "http://192.168.64.13:7015/getResources?param1=R5&param2=R4" &
sleep 0.5