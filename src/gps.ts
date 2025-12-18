import Geolocation from 'react-native-geolocation-service';

export async function getOneFix(): Promise<{lat: number; lng: number} | null> {
  return new Promise(resolve => {
    Geolocation.getCurrentPosition(
      pos =>
        resolve({
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
        }),
      _err => resolve(null),
      {
        enableHighAccuracy: true,
        timeout: 6000,
        maximumAge: 2000,
      },
    );
  });
}
