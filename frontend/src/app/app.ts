import { Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ChatbotWidget } from './chatbot-widget.component';
import { ThemeService } from './theme.service';
import { UaszSticker } from './uasz-sticker.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ChatbotWidget, UaszSticker],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly title = signal('UASZ Démarches');
  theme = inject(ThemeService);
}
