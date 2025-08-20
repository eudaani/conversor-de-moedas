# Conversor de Moedas

Este projeto é um conversor de moedas em Java que utiliza a API ExchangeRate-API para obter taxas de câmbio em tempo real. Ele oferece uma interface textual (console) para interação com o usuário, 
permitindo conversões entre várias moedas.

## Funcionalidades

- Conversão fixa entre moedas populares (USD, BRL, EUR, JPY, GBP, etc.)
- Conversão livre entre qualquer par de moedas suportadas pela API
- Visualização das taxas de câmbio a partir de uma moeda base
- Interface interativa no console

## Como executar

1. Certifique-se de ter o Java instalado (versão 11 ou superior).
2. Baixe ou clone o projeto.
3. Certifique-se de ter o Gson no classpath.
4. Compile o projeto:

```bash
javac -cp gson-2.11.0.jar CurrencyConverterApp.java
