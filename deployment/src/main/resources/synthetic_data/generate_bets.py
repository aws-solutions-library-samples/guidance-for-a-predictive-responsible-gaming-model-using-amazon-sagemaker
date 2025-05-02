#!/usr/bin/env python3

import pandas as pd
import random
from datetime import datetime, timedelta
import sys
from tqdm import tqdm  # for progress bar

def generate_random_time():
    seconds = random.randint(0, 86399)
    return f"{seconds//3600:02d}:{(seconds%3600)//60:02d}:{seconds%60:02d}"

def generate_random_odds():
    return round(random.uniform(1.0, 10.0), 1)

def format_date(date):
    return date.strftime('%-m/%-d/%Y')

def process_betting_data(input_file, output_file):
    try:
        print("Reading input file...")
        # Read space-delimited file with error handling
        df = pd.read_csv(
            input_file, 
            delim_whitespace=True, 
            dtype=str,
            error_bad_lines=False,  # Skip bad lines
            warn_bad_lines=True     # Warn about skipped lines
        )
        
        print(f"Initial shape of dataframe: {df.shape}")
        
        # Select only the columns we need
        required_columns = ['UserID', 'Date', 'ProductType', 'Turnover', 'Hold', 'NumberofBets']
        
        # Verify required columns exist
        missing_columns = [col for col in required_columns if col not in df.columns]
        if missing_columns:
            print(f"Error: Missing required columns: {missing_columns}")
            print("Available columns:", df.columns.tolist())
            return
            
        # Select only the columns we need
        df = df[required_columns]
        
        print(f"Shape after selecting required columns: {df.shape}")
        
        print("Converting data types...")
        # Convert columns
        df['UserID'] = pd.to_numeric(df['UserID'], errors='coerce')
        df['ProductType'] = pd.to_numeric(df['ProductType'], errors='coerce')
        df['Turnover'] = pd.to_numeric(df['Turnover'], errors='coerce')
        df['Hold'] = pd.to_numeric(df['Hold'], errors='coerce')
        df['NumberofBets'] = pd.to_numeric(df['NumberofBets'], errors='coerce')
        df['Date'] = pd.to_datetime(df['Date'], format='%m/%d/%Y', errors='coerce')
        
        # Remove any rows with NaN values
        df = df.dropna()
        print(f"Shape after removing NaN values: {df.shape}")
        
        # Convert NumberofBets to integer
        df['NumberofBets'] = df['NumberofBets'].astype(int)

        # Count unique UserIDs
        unique_users = len(df['UserID'].unique())
        print(f"Number of unique UserIDs: {unique_users:,}")

        # Calculate total number of bets to generate
        total_bets = df['NumberofBets'].sum()
        print(f"Total number of bets to generate: {total_bets:,}")

        # Pre-generate random times and odds
        print("Generating random values...")
        random_times = [generate_random_time() for _ in range(total_bets)]
        random_odds = [generate_random_odds() for _ in range(total_bets)]

        print("Processing records...")
        output_data = {
            'UserID': [],
            'Date': [],
            'Time': [],
            'Odds': []
        }
        
        bet_index = 0
        for _, row in tqdm(df.iterrows(), total=len(df), desc="Processing"):
            num_bets = row['NumberofBets']
            if num_bets > 0:
                output_data['UserID'].extend([row['UserID']] * num_bets)
                output_data['Date'].extend([format_date(row['Date'])] * num_bets)
                output_data['Time'].extend(random_times[bet_index:bet_index + num_bets])
                output_data['Odds'].extend(random_odds[bet_index:bet_index + num_bets])
                bet_index += num_bets

        print("Creating output DataFrame...")
        output_df = pd.DataFrame(output_data)
        
        print("Sorting data...")
        output_df = output_df.sort_values(['UserID', 'Date', 'Time'])
        
        print("Writing to file...")
        output_df.to_csv(output_file, index=False)
        
        print(f"Processing complete. Generated {len(output_df):,} records in {output_file}")
        
    except FileNotFoundError:
        print("Error: Input file not found")
    except Exception as e:
        print(f"An error occurred: {str(e)}")
        import traceback
        print(traceback.format_exc())

if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("Usage: python generate_bets.py input_file output_file")
        print("Example: python generate_bets.py raw_dataset_II synthetic_output")
        sys.exit(1)
    
    input_file = sys.argv[1]
    output_file = sys.argv[2]
    process_betting_data(input_file, output_file)