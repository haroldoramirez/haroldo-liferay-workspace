import { Injectable } from '@angular/core';
import { CoordenadasGeograficas, TipoMapaGoogle } from '../models/mapa-biogas.model';

export interface GoogleMapsLatLng {
	lat(): number;
	lng(): number;
}

export interface GoogleMapsEventListener {
	remove(): void;
}

export interface GoogleMapsLatLngBounds {
	extend(point: CoordenadasGeograficas): void;
}

export interface GoogleMapInstance {
	setCenter(latLng: CoordenadasGeograficas): void;
	panTo?(latLng: CoordenadasGeograficas): void;
	setZoom(zoom: number): void;
	setMapTypeId(mapTypeId: TipoMapaGoogle): void;
	fitBounds?(bounds: GoogleMapsLatLngBounds, padding?: number): void;
	getCenter(): GoogleMapsLatLng | undefined;
	getZoom(): number | undefined;
	getMapTypeId(): string | undefined;
	addListener(eventName: string, handler: () => void): GoogleMapsEventListener;
}

export interface GoogleMarkerOptions {
	position: CoordenadasGeograficas;
	map: GoogleMapInstance | null;
	title?: string;
	label?:
		| string
		| {
				text: string;
				color?: string;
				fontSize?: string;
				fontWeight?: string;
		  };
}

export interface GoogleMarkerInstance {
	setMap(map: GoogleMapInstance | null): void;
	addListener(eventName: string, handler: () => void): GoogleMapsEventListener;
	getPosition?(): GoogleMapsLatLng | undefined;
}

export interface GoogleInfoWindowInstance {
	setContent(content: string | HTMLElement): void;
	open(options: {
		anchor?: GoogleMarkerInstance;
		map: GoogleMapInstance;
	}): void;
	close(): void;
}

export interface GoogleMapOptions {
	center: CoordenadasGeograficas;
	zoom: number;
	mapTypeId?: TipoMapaGoogle;
	mapTypeControl?: boolean;
	streetViewControl?: boolean;
	fullscreenControl?: boolean;
	zoomControl?: boolean;
}

export interface GoogleMapsApi {
	Map: new (container: HTMLElement, options: GoogleMapOptions) => GoogleMapInstance;
	Marker?: new (options: GoogleMarkerOptions) => GoogleMarkerInstance;
	InfoWindow?: new () => GoogleInfoWindowInstance;
	LatLngBounds?: new () => GoogleMapsLatLngBounds;
}

declare global {
	interface Window {
		google?: {
			maps?: GoogleMapsApi;
		};
	}
}

const GOOGLE_MAPS_SCRIPT_BASE_URL = 'https://maps.googleapis.com/maps/api/js';

@Injectable({
	providedIn: 'root'
})
export class GoogleMapsLoaderService {
	private loadingPromise: Promise<GoogleMapsApi> | null = null;

	load(apiKey: string): Promise<GoogleMapsApi> {
		const trimmedKey = apiKey?.trim() || '';

		if (!trimmedKey) {
			return Promise.reject(
				new Error('Chave da API do Google Maps não informada.')
			);
		}

		if (typeof window !== 'undefined' && window.google?.maps) {
			return Promise.resolve(window.google.maps);
		}

		if (this.loadingPromise) {
			return this.loadingPromise;
		}

		this.loadingPromise = new Promise<GoogleMapsApi>((resolve, reject) => {
			if (typeof document === 'undefined') {
				this.loadingPromise = null;
				reject(
					new Error('Ambiente sem DOM disponível para carregar o Google Maps.')
				);
				return;
			}

			const existingScript = document.querySelector<HTMLScriptElement>(
				'script[data-google-maps-script="true"]'
			);

			const onReady = () => {
				if (window.google?.maps) {
					resolve(window.google.maps);
				} else {
					this.loadingPromise = null;
					reject(
						new Error('API JavaScript do Google Maps não ficou disponível.')
					);
				}
			};

			const onError = () => {
				this.loadingPromise = null;
				reject(new Error('Falha ao carregar o script do Google Maps.'));
			};

			if (existingScript) {
				existingScript.addEventListener('load', onReady, { once: true });
				existingScript.addEventListener('error', onError, { once: true });
				return;
			}

			const params = new URLSearchParams({
				key: trimmedKey,
				language: 'pt-BR',
				region: 'BR'
			});

			const script = document.createElement('script');
			script.src = `${GOOGLE_MAPS_SCRIPT_BASE_URL}?${params.toString()}`;
			script.async = true;
			script.defer = true;
			script.setAttribute('data-google-maps-script', 'true');
			script.addEventListener('load', onReady, { once: true });
			script.addEventListener('error', onError, { once: true });

			document.head.appendChild(script);
		});

		return this.loadingPromise;
	}
}
