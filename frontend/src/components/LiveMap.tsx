import 'leaflet/dist/leaflet.css';
import { memo, useEffect } from 'react';
import { CircleMarker, MapContainer, TileLayer, Tooltip, useMap } from 'react-leaflet';
import type { LatLng } from '../types';

/** Moves the map view when the agent moves. The map itself is NOT recreated. */
function FollowAgent({ position }: { position: LatLng }) {
  const map = useMap();
  useEffect(() => {
    map.panTo([position.lat, position.lng]);
  }, [map, position]);
  return null;
}

function LiveMap({ position }: { position: LatLng }) {
  return (
    <MapContainer center={[position.lat, position.lng]} zoom={16} className="map" scrollWheelZoom={false}>
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      {/* Only this marker's position changes on each update */}
      <CircleMarker center={[position.lat, position.lng]} radius={10} pathOptions={{ color: '#2563eb', fillOpacity: 0.8 }}>
        <Tooltip>Delivery agent</Tooltip>
      </CircleMarker>
      <FollowAgent position={position} />
    </MapContainer>
  );
}

export default memo(LiveMap);
