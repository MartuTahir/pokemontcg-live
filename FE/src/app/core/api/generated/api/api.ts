export * from './cards.service';
import { CardsService } from './cards.service';
export * from './cards.serviceInterface';
export * from './ping-controller.service';
import { PingControllerService } from './ping-controller.service';
export * from './ping-controller.serviceInterface';
export const APIS = [CardsService, PingControllerService];
